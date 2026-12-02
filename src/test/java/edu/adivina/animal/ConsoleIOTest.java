package edu.adivina.animal;

import edu.adivina.animal.ui.ConsoleIO;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Pruebas de la validacion de entrada por consola.
 */
class ConsoleIOTest {

    private static ConsoleIO io(String input, ByteArrayOutputStream sink) {
        return new ConsoleIO(new ByteArrayInputStream(input.getBytes(StandardCharsets.UTF_8)),
                new PrintStream(sink, true, StandardCharsets.UTF_8));
    }

    @ParameterizedTest(name = "\"{0}\" -> {1}")
    @DisplayName("parseYesNo acepta s/n en cualquier capitalizacion y sus variantes")
    @CsvSource({
            "s, true",
            "S, true",
            "si, true",
            "SI, true",
            "sí, true",
            "n, false",
            "N, false",
            "no, false",
            "NO, false",
            "  s  , true"
    })
    void parseYesNoAcceptsValidAnswers(String raw, boolean expected) {
        assertEquals(expected, ConsoleIO.parseYesNo(raw));
    }

    @ParameterizedTest
    @DisplayName("parseYesNo rechaza respuestas no reconocidas")
    @ValueSource(strings = {"", "x", "tal vez", "si no", "s/n", "2"})
    void parseYesNoRejectsInvalid(String raw) {
        assertNull(ConsoleIO.parseYesNo(raw));
    }

    @Test
    @DisplayName("parseYesNo tolera null")
    void parseYesNoNull() {
        assertNull(ConsoleIO.parseYesNo(null));
    }

    @Test
    @DisplayName("askYesNo repite la pregunta hasta recibir una respuesta valida")
    void askYesNoReprompts() {
        ByteArrayOutputStream sink = new ByteArrayOutputStream();
        ConsoleIO io = io("quizas\nn\n", sink);
        assertFalse(io.askYesNo("¿Vuela?"));
        String out = sink.toString(StandardCharsets.UTF_8);
        assertTrue(out.contains("Respuesta no valida"));
        assertTrue(out.contains("(s/n)"));
    }

    @Test
    @DisplayName("readMenuOption solo acepta opciones dentro del rango")
    void menuOptionValidatesRange() {
        ByteArrayOutputStream sink = new ByteArrayOutputStream();
        ConsoleIO io = io("9\nabc\n0\n3\n", sink);
        assertEquals(3, io.readMenuOption(1, 4, "Escribe un numero entre 1 y 4."));
        String out = sink.toString(StandardCharsets.UTF_8);
        assertEquals(3, out.split("Opcion no valida", -1).length - 1, "Debe haber 3 avisos");
    }

    @Test
    @DisplayName("readNonEmpty no acepta lineas vacias")
    void readNonEmptyReprompts() {
        ByteArrayOutputStream sink = new ByteArrayOutputStream();
        ConsoleIO io = io("\n   \npulpo\n", sink);
        assertEquals("pulpo", io.readNonEmpty("Animal: "));
        assertTrue(sink.toString(StandardCharsets.UTF_8).contains("no puede estar vacio"));
    }
}
