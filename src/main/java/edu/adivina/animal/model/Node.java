package edu.adivina.animal.model;

import java.util.Objects;

/**
 * Nodo del arbol de decision binario.
 *
 * <p>Un nodo es <b>interno</b> (una pregunta de Si/No) o <b>hoja</b> (un animal).
 * La distincion es estructural: un nodo es hoja si y solo si {@link #getYesChild()} y
 * {@link #getNoChild()} son {@code null}.</p>
 *
 * <p>Invariante de la clase:</p>
 * <ul>
 *   <li>Si es hoja: {@code question == null} o vacia, y {@code animal != null}.</li>
 *   <li>Si es interno: {@code question != null}, {@code animal == null} y ambos hijos existen,
 *       ambos animales y con etiquetas distintas (un Si y un No).</li>
 * </ul>
 *
 * <p>La clase es mutable a proposito: el aprendizaje incremental transforma una hoja en un nodo
 * interno sin reconstruir el arbol (ver {@link edu.adivina.animal.logic.DecisionTree#learn}).</p>
 */
public class Node {

    /** Identificador del nodo (util para depuracion y para el dibujo ASCII). */
    private String id;

    /** Texto de la pregunta (solo nodos internos). Ej: "¿Vive en el agua?". */
    private String question;

    /** Nombre del animal (solo hojas). Ej: "pulpo". */
    private String animal;

    /** Rama que se toma cuando el usuario responde "s". */
    private Node yesChild;

    /** Rama que se toma cuando el usuario responde "n". */
    private Node noChild;

    /** Constructor sin argumentos requerido por Gson. */
    public Node() {
    }

    /** Crea una hoja. */
    public static Node leaf(String animal) {
        Node n = new Node();
        n.animal = Objects.requireNonNull(animal, "animal");
        n.question = null;
        return n;
    }

    /** Crea un nodo interno con sus dos ramas. */
    public static Node question(String question, Node yesChild, Node noChild) {
        Node n = new Node();
        n.question = Objects.requireNonNull(question, "question");
        n.animal = null;
        n.yesChild = Objects.requireNonNull(yesChild, "yesChild");
        n.noChild = Objects.requireNonNull(noChild, "noChild");
        return n;
    }

    /** @return {@code true} si el nodo representa un animal (no tiene hijos). */
    public boolean isLeaf() {
        return yesChild == null && noChild == null;
    }

    /** @return cantidad de nodos del subarbol cuya raiz es este nodo. */
    public int size() {
        return isLeaf() ? 1 : 1 + yesChild.size() + noChild.size();
    }

    /** @return cantidad de hojas (animales) del subarbol. */
    public int countLeaves() {
        return isLeaf() ? 1 : yesChild.countLeaves() + noChild.countLeaves();
    }

    /** @return altura del subarbol (una hoja tiene altura 0). */
    public int height() {
        return isLeaf() ? 0 : 1 + Math.max(yesChild.height(), noChild.height());
    }

    /** @return cantidad de preguntas del subarbol (nodos internos). */
    public int countQuestions() {
        return isLeaf() ? 0 : 1 + yesChild.countQuestions() + noChild.countQuestions();
    }

    /**
     * Busca recursivamente una hoja por nombre de animal (sin distinguir mayusculas).
     *
     * @return la hoja encontrada o {@code null} si el animal no esta en el subarbol.
     */
    public Node findLeaf(String animalName) {
        if (isLeaf()) {
            return animal.equalsIgnoreCase(animalName) ? this : null;
        }
        Node found = yesChild.findLeaf(animalName);
        return found != null ? found : noChild.findLeaf(animalName);
    }

    /** @return {@code true} si el nombre de animal ya existe en el subarbol. */
    public boolean containsAnimal(String animalName) {
        return findLeaf(animalName) != null;
    }

    // ------------------------------------------------------------------
    // Getters / setters (Gson los usa por reflexion)
    // ------------------------------------------------------------------

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getQuestion() {
        return question;
    }

    public void setQuestion(String question) {
        this.question = question;
    }

    public String getAnimal() {
        return animal;
    }

    public void setAnimal(String animal) {
        this.animal = animal;
    }

    public Node getYesChild() {
        return yesChild;
    }

    public void setYesChild(Node yesChild) {
        this.yesChild = yesChild;
    }

    public Node getNoChild() {
        return noChild;
    }

    public void setNoChild(Node noChild) {
        this.noChild = noChild;
    }

    /**
     * Descripcion corta del nodo.
     *
     * @return {@code "ANIMAL: pulpo"} o {@code "PREGUNTA: ¿Vive en el agua?"}
     */
    public String describe() {
        return isLeaf() ? "ANIMAL: " + animal : "PREGUNTA: " + question;
    }

    @Override
    public String toString() {
        return describe();
    }
}
