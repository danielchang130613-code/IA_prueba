package edu.adivina.animal.ui;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;

/**
 * Entrada/salida de consola con validacion centralizada.
 *
 * <p>Se abstrae {@code System.in} / {@code System.out} para poder inyectar streams en memoria en
 * los tests de integracion del juego.</p>
 *
 * <p>Si la entrada se agota (Ctrl+D o fin de una tuberia), se lanza {@link EndOfInputException}:
 * la aplicacion la captura y guarda la base antes de terminar, en lugar de entrar en un bucle de
 * validacion infinito.</p>
 */
public class ConsoleIO {

    private final BufferedReader reader;
    private final PrintStream out;

    /** Salida estandar de la aplicacion. */
    public ConsoleIO() {
        this(System.in, System.out);
    }

    /**
     * @param in  flujo de entrada
     * @param out flujo de salida
     */
    public ConsoleIO(InputStream in, PrintStream out) {
        this.reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
        this.out = out;
    }

    /** Imprime una linea. */
    public void println(String text) {
        out.println(text);
    }

    /** Imprime una linea en blanco. */
    public void println() {
        out.println();
    }

    /** Imprime texto sin salto de linea (para prompts). */
    public void print(String text) {
        out.print(text);
        out.flush();
    }

    /**
     * Lee una linea del flujo de entrada.
     *
     * @return la linea sin el salto final
     * @throws EndOfInputException si el flujo se ha agotado
     */
    public String readLine() {
        try {
            String line = reader.readLine();
            if (line == null) {
                throw new EndOfInputException();
            }
            return line;
        } catch (IOException e) {
            throw new EndOfInputException("Error de lectura: " + e.getMessage());
        }
    }

    /**
     * Pregunta de Si/No con validacion: acepta "s", "si", "sí", "n", "no" (sin distinguir
     * mayusculas ni acentos). Repite hasta obtener una respuesta valida.
     *
     * @param question texto de la pregunta
     * @return {@code true} para si, {@code false} para no
     * @throws EndOfInputException si la entrada se agota
     */
    public boolean askYesNo(String question) {
        while (true) {
            print(question + " (s/n): ");
            String raw = readLine();
            Boolean value = parseYesNo(raw);
            if (value != null) {
                return value;
            }
            println("  Respuesta no valida. Escribe 's' para si o 'n' para no.");
        }
    }

    /**
     * Interpreta una respuesta Si/No.
     *
     * @param raw texto introducido por el usuario
     * @return {@code TRUE}/{@code FALSE} o {@code null} si no es una respuesta valida
     */
    public static Boolean parseYesNo(String raw) {
        if (raw == null) {
            return null;
        }
        String v = raw.trim().toLowerCase().replace("í", "i");
        switch (v) {
            case "s":
            case "si":
            case "y":
            case "yes":
            case "1":
                return Boolean.TRUE;
            case "n":
            case "no":
            case "0":
                return Boolean.FALSE;
            default:
                return null;
        }
    }

    /**
     * Lee un texto no vacio.
     *
     * @param prompt mensaje mostrado al usuario
     * @return texto recortado, nunca vacio
     */
    public String readNonEmpty(String prompt) {
        while (true) {
            print(prompt);
            String line = readLine().trim();
            if (!line.isEmpty()) {
                return line;
            }
            println("  El texto no puede estar vacio. Intenta de nuevo.");
        }
    }

    /**
     * Lee una opcion de menu dentro de un rango.
     *
     * @param min  opcion minima valida
     * @param max  opcion maxima valida
     * @param hint texto de ayuda mostrado si la opcion no es valida
     * @return opcion elegida
     */
    public int readMenuOption(int min, int max, String hint) {
        while (true) {
            print("Opcion: ");
            String raw = readLine().trim();
            try {
                int value = Integer.parseInt(raw);
                if (value >= min && value <= max) {
                    return value;
                }
            } catch (NumberFormatException ignored) {
                // Se informa abajo con el mismo mensaje.
            }
            println("  Opcion no valida. " + hint);
        }
    }

    /** Imprime una linea separadora. */
    public void separator() {
        println("------------------------------------------------------------");
    }

    public PrintStream getOut() {
        return out;
    }
}
