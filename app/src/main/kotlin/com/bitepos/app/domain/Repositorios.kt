package com.bitepos.app.domain

import kotlinx.coroutines.flow.Flow

/*
 * RNF05: el núcleo (kernel) de negocio solo conoce estas interfaces. Para otro giro gastronómico
 * se cambia el catálogo (datos) y la vista; la lógica de pedidos, pagos, estados y reportes
 * (Reglas.kt + estos contratos) permanece igual. Firebase queda confinado al paquete `data`.
 */
interface AuthRepositorio {
    suspend fun restaurarSesion(): Sesion?
    suspend fun iniciarSesionAdmin(email: String, password: String): Sesion
    suspend fun iniciarSesionCocinero(negocioId: String, pin: String): Sesion
    suspend fun registrarNegocio(nombre: String, email: String, password: String, pin: String): Sesion
    fun cerrarSesion()
}

interface CatalogoRepositorio {
    fun productos(negocioId: String): Flow<List<Producto>>
    suspend fun guardar(negocioId: String, producto: Producto)
    suspend fun eliminar(negocioId: String, productoId: String)
    suspend fun cargarMenuEjemplo(negocioId: String)
}

interface PedidosRepositorio {
    /** RF07/RF10: cobra, asigna folio diario consecutivo y publica el ticket en cocina, todo atómico. */
    suspend fun cobrarYEnviarACocina(
        negocioId: String,
        lineas: List<LineaPedido>,
        metodoPago: MetodoPago,
        modalidad: Modalidad
    ): Pedido

    fun pedidosDelDia(negocioId: String, fechaDia: String): Flow<List<Pedido>>
    fun pedidosRango(negocioId: String, desde: String, hasta: String): Flow<List<Pedido>>
    fun cocinaDelDia(negocioId: String, fechaDia: String): Flow<List<TicketCocina>>
    fun colaCocina(negocioId: String): Flow<List<TicketCocina>>
    suspend fun marcarLista(negocioId: String, ordenId: String)
    suspend fun marcarEntregada(negocioId: String, ordenId: String)
}
