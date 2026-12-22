package com.fiscalimplify.fiscalimplify.commons.enums;

import com.fiscalimplify.fiscalimplify.commons.validation.DomainGuard;
import java.util.Set;

/**
 * Enum de estado que declara as próprias transições. Uma mudança não declarada é recusada.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
public interface LifecycleEnum<E extends Enum<E> & LifecycleEnum<E>> extends DomainEnum {

	Set<E> nextStates();

	default E transitionTo(E target) {
		DomainGuard.require(nextStates().contains(target), "invalid_state_transition",
				"Não é possível passar de " + getLabel() + " para " + target.getLabel() + ".");
		return target;
	}

}
