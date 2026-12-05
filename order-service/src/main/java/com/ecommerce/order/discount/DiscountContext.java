package com.ecommerce.order.discount;

import java.time.LocalDateTime;

/**
 * Datos de la orden necesarios para evaluar las reglas de descuento.
 *
 * @param orderDate        momento en que se registra la orden
 * @param randomOrder      si la orden fue generada con la funcion de pedido aleatorio
 * @param frequentCustomer si el cliente cumple la condicion de cliente frecuente
 */
public record DiscountContext(LocalDateTime orderDate, boolean randomOrder, boolean frequentCustomer) {
}
