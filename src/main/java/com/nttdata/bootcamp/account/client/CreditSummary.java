package com.nttdata.bootcamp.account.client;

/**
 * Resumen crediticio de un cliente (obtenido de credit-service).
 *
 * @param customerId id del cliente
 * @param hasCreditCard tiene al menos una tarjeta de crédito
 * @param hasOverdueDebt tiene alguna deuda vencida
 */
public record CreditSummary(String customerId, boolean hasCreditCard, boolean hasOverdueDebt) {}
