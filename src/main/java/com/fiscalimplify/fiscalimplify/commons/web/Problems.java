package com.fiscalimplify.fiscalimplify.commons.web;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;

/**
 * Monta respostas de erro no formato RFC 9457, sempre com a propriedade code.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class Problems {

	public static ProblemDetail of(HttpStatusCode status, String code, String detail) {
		ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
		problem.setProperty("code", code);
		return problem;
	}

}
