package com.fiscalimplify.fiscalimplify.invoice.vo;

import com.fiscalimplify.fiscalimplify.commons.vo.AccessKey;

/**
 * XML assinado de uma nota, com a chave e o digest da assinatura.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
public record SignedInvoice(AccessKey accessKey, String xml, String digestValue) {
}
