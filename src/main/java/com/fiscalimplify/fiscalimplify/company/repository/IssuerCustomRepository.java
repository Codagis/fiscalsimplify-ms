package com.fiscalimplify.fiscalimplify.company.repository;

import com.fiscalimplify.fiscalimplify.company.dto.IssuerSummaryDto;
import org.springframework.data.domain.Page;

/**
 * Consultas das empresas emitentes.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
public interface IssuerCustomRepository {

	Page<IssuerSummaryDto> search(int page, int size);

}
