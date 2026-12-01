package com.bitepos.app.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.bitepos.app.BiteposApp
import com.bitepos.app.data.traducirErrorPublico
import com.bitepos.app.domain.Analitica
import com.bitepos.app.domain.Carrito
import com.bitepos.app.domain.Corte
import com.bitepos.app.domain.EstadoOrden
import com.bitepos.app.domain.LineaPedido
import com.bitepos.app.domain.MetodoPago
import com.bitepos.app.domain.Modalidad
import com.bitepos.app.domain.Pedido
import com.bitepos.app.domain.PedidoConEstado
import com.bitepos.app.domain.Periodo
import com.bitepos.app.domain.Producto
import com.bitepos.app.domain.Reglas
import com.bitepos.app.domain.Sesion
import com.bitepos.app.domain.TicketCocina
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate

private fun Application.contenedor() = (this as BiteposApp).contenedor

// ====================================================================================
// Sesión / acceso (RF02, RF03)
// ====================================================================================

data class CredencialesNuevas(val codigoNegocio: String, val pin: String)

class SesionVM(app: Application) : AndroidViewModel(app) {
    sealed interface Estado {
        data object Cargando : Estado
        data object SinSesion : Estado
        data class Activa(val sesion: Sesion, val instancia: Long) : Estado
    }

    private val repo = app.contenedor().auth
    private var contador = 0L

    private val _estado = MutableStateFlow<Estado>(Estado.Cargando)
    val estado: StateFlow<Estado> = _estado.asStateFlow()
    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()
    private val _ocupado = MutableStateFlow(false)
    val ocupado: StateFlow<Boolean> = _ocupado.asStateFlow()
    private val _credenciales = MutableStateFlow<CredencialesNuevas?>(null)
    val credencialesNuevas: StateFlow<CredencialesNuevas?> = _credenciales.asStateFlow()

    init {
        viewModelScope.launch {
            val sesion = try {
                repo.restaurarSesion()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                null
            }
            _estado.value = if (sesion != null) Estado.Activa(sesion, ++contador) else Estado.SinSesion
        }
    }

    fun loginAdmin(email: String, password: String) = ejecutar { repo.iniciarSesionAdmin(email, password) }
    fun loginCocinero(negocioId: String, pin: String) = ejecutar { repo.iniciarSesionCocinero(negocioId, pin) }

    fun registrar(nombre: String, email: String, password: String, pin: String) = ejecutar {
        val sesion = repo.registrarNegocio(nombre, email, password, pin)
        // Menú de Muuu-Burgers listo desde el primer inicio (si falla, queda el botón en la pestaña Menú).
        try {
            getApplication<Application>().contenedor().catalogo.cargarMenuEjemplo(sesion.negocioId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
        }
        _credenciales.value = CredencialesNuevas(sesion.negocioId, pin)
        sesion
    }

    fun cerrarSesion() {
        repo.cerrarSesion()
        _estado.value = Estado.SinSesion
    }

    fun limpiarError() { _error.value = null }
    fun cerrarCredenciales() { _credenciales.value = null }

    private fun ejecutar(bloque: suspend () -> Sesion) {
        if (_ocupado.value) return
        viewModelScope.launch {
            _ocupado.value = true
            _error.value = null
            try {
                _estado.value = Estado.Activa(bloque(), ++contador)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _error.value = traducirErrorPublico(e)
            } finally {
                _ocupado.value = false
            }
        }
    }
}

// ====================================================================================
// Administrador: pedido, tablero, reportes y catálogo
// ====================================================================================

@OptIn(ExperimentalCoroutinesApi::class)
class AdminVM(app: Application, val negocioId: String) : AndroidViewModel(app) {
    private val contenedor = app.contenedor()
    private val catalogo = contenedor.catalogo
    private val pedidos = contenedor.pedidos

    private val _avisos = MutableSharedFlow<String>(extraBufferCapacity = 16)
    val avisos: SharedFlow<String> = _avisos.asSharedFlow()

    /** Fecha actual que se refresca sola: el tablero cambia de día a medianoche. */
    private val diaActual = flow {
        while (true) {
            emit(Reglas.fechaHoy())
            delay(60_000)
        }
    }.distinctUntilChanged()

    // ---------- Catálogo ----------
    val productos: StateFlow<List<Producto>> = catalogo.productos(negocioId)
        .catch { _avisos.tryEmit("Catálogo: ${traducirErrorPublico(it)}"); emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    fun guardarProducto(producto: Producto) = lanzar { catalogo.guardar(negocioId, producto) }
    fun eliminarProducto(id: String) = lanzar { catalogo.eliminar(negocioId, id) }
    fun cargarMenuEjemplo() = lanzar { catalogo.cargarMenuEjemplo(negocioId) }

    // ---------- Toma de pedido (RF06, RF07, RF08, RF09) ----------
    private val _carrito = MutableStateFlow(Carrito())
    val carrito: StateFlow<Carrito> = _carrito.asStateFlow()
    private val _cobrando = MutableStateFlow(false)
    val cobrando: StateFlow<Boolean> = _cobrando.asStateFlow()
    private val _errorCobro = MutableStateFlow<String?>(null)
    val errorCobro: StateFlow<String?> = _errorCobro.asStateFlow()
    private val _ultimoPedido = MutableStateFlow<Pedido?>(null)
    val ultimoPedido: StateFlow<Pedido?> = _ultimoPedido.asStateFlow()

    fun agregar(linea: LineaPedido) = _carrito.update { it.copy(lineas = it.lineas + linea) }

    fun cambiarCantidad(key: String, delta: Int) = _carrito.update { c ->
        c.copy(lineas = c.lineas.mapNotNull { l ->
            if (l.key != key) l else l.copy(cantidad = l.cantidad + delta).takeIf { it.cantidad > 0 }
        })
    }

    fun quitar(key: String) = _carrito.update { c -> c.copy(lineas = c.lineas.filterNot { it.key == key }) }
    fun fijarModalidad(m: Modalidad) = _carrito.update { it.copy(modalidad = m) }
    fun vaciarCarrito() { _carrito.value = Carrito(); _errorCobro.value = null }
    fun limpiarErrorCobro() { _errorCobro.value = null }
    fun cerrarComprobante() { _ultimoPedido.value = null }

    /** RF07: la orden solo se publica en cocina cuando esta función termina con éxito. */
    fun cobrar(metodo: MetodoPago) {
        val carrito = _carrito.value
        val modalidad = carrito.modalidad
        if (modalidad == null) {
            _errorCobro.value = "Indica si es para comer aquí o para llevar"
            return
        }
        if (carrito.lineas.isEmpty() || _cobrando.value) return
        _cobrando.value = true
        _errorCobro.value = null
        viewModelScope.launch {
            try {
                val pedido = pedidos.cobrarYEnviarACocina(negocioId, carrito.lineas, metodo, modalidad)
                _carrito.value = Carrito()
                _ultimoPedido.value = pedido
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _errorCobro.value = traducirErrorPublico(e)
            } finally {
                _cobrando.value = false
            }
        }
    }

    // ---------- Tablero en vivo (RF12, RF14) ----------
    val tablero: StateFlow<List<PedidoConEstado>> = diaActual
        .flatMapLatest { dia ->
            combine(
                pedidos.pedidosDelDia(negocioId, dia),
                pedidos.cocinaDelDia(negocioId, dia)
            ) { p: List<Pedido>, k: List<TicketCocina> -> Reglas.armarTablero(p, k) }
        }
        .catch { _avisos.tryEmit("Tablero: ${traducirErrorPublico(it)}"); emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    fun entregar(ordenId: String) = lanzar { pedidos.marcarEntregada(negocioId, ordenId) }

    init {
        // RF12: aviso al Administrador cuando el cocinero termina una orden.
        viewModelScope.launch {
            var previo: Map<String, EstadoOrden>? = null
            tablero.collect { lista ->
                val anterior = previo
                if (anterior != null) {
                    lista.filter { anterior[it.pedido.id] == EstadoOrden.EN_PREPARACION && it.estado == EstadoOrden.LISTA }
                        .forEach { _avisos.tryEmit("Orden #${it.pedido.folio} lista para entregar") }
                }
                previo = lista.associate { it.pedido.id to it.estado }
            }
        }
    }

    // ---------- Corte de caja (RF15) ----------
    private val _fechaCorte = MutableStateFlow(LocalDate.now())
    val fechaCorte: StateFlow<LocalDate> = _fechaCorte.asStateFlow()

    val corte: StateFlow<Corte> = _fechaCorte
        .flatMapLatest { fecha -> pedidos.pedidosDelDia(negocioId, fecha.toString()) }
        .map { Reglas.calcularCorte(it) }
        .catch { _avisos.tryEmit("Corte: ${traducirErrorPublico(it)}"); emit(Reglas.calcularCorte(emptyList())) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, Reglas.calcularCorte(emptyList()))

    fun moverFechaCorte(dias: Long) {
        val nueva = _fechaCorte.value.plusDays(dias)
        if (!nueva.isAfter(LocalDate.now())) _fechaCorte.value = nueva
    }

    fun irAHoy() { _fechaCorte.value = LocalDate.now() }

    // ---------- Analítica de ventas (RF16) ----------
    private val _periodo = MutableStateFlow(Periodo.SIETE)
    val periodo: StateFlow<Periodo> = _periodo.asStateFlow()
    private val _diaSemana = MutableStateFlow<DayOfWeek?>(null)
    val diaSemana: StateFlow<DayOfWeek?> = _diaSemana.asStateFlow()

    fun elegirPeriodo(p: Periodo) { _periodo.value = p }
    fun elegirDiaSemana(d: DayOfWeek?) { _diaSemana.value = d }

    val analitica: StateFlow<Analitica?> = _periodo
        .flatMapLatest { p ->
            val hoy = LocalDate.now()
            pedidos.pedidosRango(negocioId, hoy.minusDays(p.diasAtras).toString(), hoy.toString())
        }
        .let { rango ->
            combine(rango, productos, _diaSemana) { p, prods, dia -> Reglas.calcularAnalitica(p, prods, dia) as Analitica? }
        }
        .catch { _avisos.tryEmit("Reporte: ${traducirErrorPublico(it)}"); emit(null) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private fun lanzar(bloque: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                bloque()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _avisos.tryEmit(traducirErrorPublico(e))
            }
        }
    }
}

private inline fun <T> MutableStateFlow<T>.update(f: (T) -> T) {
    value = f(value)
}

class AdminVMFactory(private val app: Application, private val negocioId: String) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T = AdminVM(app, negocioId) as T
}

// ====================================================================================
// Cocinero (RF11, RF12, RF17): solo ve la cola de preparación, sin montos
// ====================================================================================

class CocineroVM(app: Application, private val negocioId: String) : AndroidViewModel(app) {
    private val pedidos = app.contenedor().pedidos

    private val _mensaje = MutableStateFlow<String?>(null)
    val mensaje: StateFlow<String?> = _mensaje.asStateFlow()

    val cola: StateFlow<List<TicketCocina>> = pedidos.colaCocina(negocioId)
        .catch { _mensaje.value = traducirErrorPublico(it); emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    fun marcarLista(id: String) {
        viewModelScope.launch {
            try {
                pedidos.marcarLista(negocioId, id)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _mensaje.value = traducirErrorPublico(e)
            }
        }
    }

    fun limpiarMensaje() { _mensaje.value = null }
}

class CocineroVMFactory(private val app: Application, private val negocioId: String) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T = CocineroVM(app, negocioId) as T
}
