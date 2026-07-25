package uy.com.faller.adapters.logging;

/**
 * Enmascarado de datos personales antes de que lleguen a las trazas.
 * <p>
 * Los adaptadores registran destinatarios para poder operar el sistema, pero un log es un artefacto
 * que se replica, se agrega y se retiene: guardar la dirección completa en texto plano multiplica la
 * superficie de exposición sin aportar nada que el {@code notificationId} no permita reconstruir
 * consultando el registro persistido.
 * </p>
 * Utilidad pura y estática: sin estado, sin Spring y sin dependencias del dominio.
 */
public final class PiiMasker {

    private static final String MASK = "***";

    private PiiMasker() {
    }

    /**
     * Enmascara un destinatario preservando lo mínimo para reconocerlo en una investigación:
     * en direcciones de correo se conserva la inicial y el dominio, en cualquier otro identificador
     * el primer y el último carácter.
     *
     * @param value valor a enmascarar (admite nulo)
     * @return valor enmascarado, nunca nulo
     */
    public static String mask(String value) {
        if (value == null || value.isBlank()) {
            return MASK;
        }

        int atIndex = value.indexOf('@');
        if (atIndex > 0) {
            return maskLocalPart(value.substring(0, atIndex)) + value.substring(atIndex);
        }

        return maskOpaque(value);
    }

    private static String maskLocalPart(String localPart) {
        return localPart.length() > 1 ? localPart.charAt(0) + MASK : MASK;
    }

    private static String maskOpaque(String value) {
        return value.length() > 3
                ? value.charAt(0) + MASK + value.charAt(value.length() - 1)
                : MASK;
    }
}
