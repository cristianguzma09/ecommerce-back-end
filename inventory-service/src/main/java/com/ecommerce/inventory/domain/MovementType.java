package com.ecommerce.inventory.domain;

/** Tipos de movimiento de inventario. */
public enum MovementType {
    /** Entrada de mercancia o devolucion por cancelacion de orden. */
    IN,
    /** Salida por venta. */
    OUT,
    /** Ajuste manual realizado por un administrador. */
    ADJUST
}
