package com.fiscalimplify.fiscalimplify.danfe.vo;

/**
 * PDF gerado e a quantidade de páginas.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
public record DanfeFile(byte[] content, int pages) {
}
