package uy.com.faller.adapters.logging;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Pruebas unitarias del enmascarado de datos personales.
 * La garantía que interesa afirmar no es el formato exacto, sino que el valor original
 * nunca aparezca completo en la salida.
 */
class PiiMaskerTest {

    @ParameterizedTest
    @CsvSource({
            "destinatario@example.com, d***@example.com",
            "a@example.com, ***@example.com",
            "+59899123456, +***6",
            "abc, ***"
    })
    @DisplayName("Debe conservar solo lo mínimo para reconocer el destinatario")
    void shouldMaskPreservingMinimalContext(String value, String expected) {
        assertThat(PiiMasker.mask(value)).isEqualTo(expected);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   "})
    @DisplayName("Debe devolver la máscara ante valores ausentes en lugar de propagar nulos al log")
    void shouldReturnMaskForAbsentValues(String value) {
        assertThat(PiiMasker.mask(value)).isEqualTo("***");
    }

    @Test
    @DisplayName("No debe filtrar nunca la parte local completa de una dirección de correo")
    void shouldNeverLeakFullLocalPart() {
        String masked = PiiMasker.mask("juan.perez@dreadnought.local");

        assertThat(masked)
                .doesNotContain("juan.perez")
                .endsWith("@dreadnought.local");
    }
}
