package uy.com.faller.adapters.in.web.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Valida que el canal solicitado tenga un procesador de despacho implementado.
 * Canales soportados: {@code LOG}, {@code EMAIL}, {@code SERVICE}. El resto se rechaza en ingreso (HTTP 400).
 */
@Documented
@Constraint(validatedBy = SupportedChannelValidator.class)
@Target({ElementType.FIELD, ElementType.PARAMETER, ElementType.RECORD_COMPONENT})
@Retention(RetentionPolicy.RUNTIME)
public @interface SupportedChannel {

    String message() default "El canal indicado no está soportado aún";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
