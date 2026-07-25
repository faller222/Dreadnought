package uy.com.faller.adapters.in.web.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import uy.com.faller.domain.model.Channel;

/**
 * Lista blanca de canales con procesador implementado. Null lo deja a {@code @NotNull}.
 */
public class SupportedChannelValidator implements ConstraintValidator<SupportedChannel, Channel> {

    @Override
    public boolean isValid(Channel value, ConstraintValidatorContext context) {
        if (value == null) {
            return true;
        }
        return value == Channel.LOG || value == Channel.EMAIL || value == Channel.SERVICE;
    }
}
