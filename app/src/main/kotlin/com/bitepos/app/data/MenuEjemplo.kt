package com.bitepos.app.data

import com.bitepos.app.domain.Modificador

/** Menú de Muuu-Burgers. Las fotos se toman de assets/menu/<archivo>. */
internal data class ProductoEjemplo(
    val nombre: String,
    val descripcion: String,
    val precio: Double,
    val categoria: String,
    val archivoFoto: String,
    val extras: List<Modificador>
)

internal object MenuEjemplo {
    // Extras pedidos: piña, queso y tocino
    private val extras = listOf(
        Modificador("Piña", 10.0),
        Modificador("Queso", 12.0),
        Modificador("Tocino", 18.0)
    )

    val productos = listOf(
        // Hamburguesas
        ProductoEjemplo("Hamburguesa Sencilla", "Carne de res, queso amarillo, lechuga, jitomate y cebolla en pan de ajonjolí", 65.0, "Hamburguesas", "sencilla.jpg", extras),
        ProductoEjemplo("Hamburguesa Doble", "Doble carne de res, doble queso, lechuga, jitomate y aderezo especial", 95.0, "Hamburguesas", "doble.jpg", extras),
        ProductoEjemplo("Hamburguesa Hawaiana", "Carne de res, piña asada, queso, lechuga y aderezo", 85.0, "Hamburguesas", "hawaiana.jpg", extras),
        ProductoEjemplo("Hamburguesa con Tocino", "Carne de res, tocino crujiente, queso, jitomate y lechuga", 99.0, "Hamburguesas", "tocino.jpg", extras),
        ProductoEjemplo("Hamburguesa de Pollo", "Pechuga de pollo a la plancha, lechuga, jitomate y aderezo de la casa", 89.0, "Hamburguesas", "pollo.jpg", extras),
        // Combos: hamburguesa + papas + refresco
        ProductoEjemplo("Combo Sencilla", "Hamburguesa sencilla + papas a la francesa + refresco", 110.0, "Combos", "sencilla.jpg", extras),
        ProductoEjemplo("Combo Doble", "Hamburguesa doble + papas a la francesa + refresco", 140.0, "Combos", "doble.jpg", extras),
        ProductoEjemplo("Combo Hawaiana", "Hamburguesa hawaiana + papas a la francesa + refresco", 130.0, "Combos", "hawaiana.jpg", extras),
        ProductoEjemplo("Combo Tocino", "Hamburguesa con tocino + papas a la francesa + refresco", 145.0, "Combos", "tocino.jpg", extras),
        // Complementos
        ProductoEjemplo("Papas a la francesa", "Porción individual", 40.0, "Papas", "", emptyList()),
        ProductoEjemplo("Refresco", "Vaso 355 ml", 28.0, "Bebidas", "", emptyList()),
        ProductoEjemplo("Agua de sabor", "Vaso 500 ml", 28.0, "Bebidas", "", emptyList())
    )
}
