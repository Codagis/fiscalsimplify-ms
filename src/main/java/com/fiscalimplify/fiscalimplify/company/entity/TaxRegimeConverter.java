package com.fiscalimplify.fiscalimplify.company.entity;

import com.fiscalimplify.fiscalimplify.company.enums.TaxRegime;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;
import java.util.Optional;

/**
 * Grava o regime tributário pelo código numérico do CRT, como a tabela já fazia.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
@Converter
public class TaxRegimeConverter implements AttributeConverter<TaxRegime, Integer> {

	@Override
	public Integer convertToDatabaseColumn(TaxRegime regime) {
		return Optional.ofNullable(regime).map(TaxRegime::getCode).orElse(null);
	}

	@Override
	public TaxRegime convertToEntityAttribute(Integer code) {
		return Optional.ofNullable(code).map(TaxRegime::of).orElse(null);
	}

}
