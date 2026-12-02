package edu.adivina.animal.ui;

/**
 * Se lanza cuando la entrada estandar se agota (Ctrl+D, fin de una tuberia o redireccion).
 *
 * <p>Sin esta excepcion, cualquier bucle de validacion ({@code while (respuesta != valida)})
 * giraria indefinidamente al recibir cadenas vacias de un flujo cerrado.</p>
 */
public class EndOfInputException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public EndOfInputException() {
        super("Fin de la entrada estandar");
    }

    public EndOfInputException(String message) {
        super(message);
    }
}
