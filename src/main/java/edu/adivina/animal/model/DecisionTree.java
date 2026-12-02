package edu.adivina.animal.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Arbol de decision binario que representa la base de conocimiento.
 *
 * <p>Responsabilidades:</p>
 * <ul>
 *   <li><b>Recorrido</b>: dado un "oraculo" (el usuario) que responde Si/No, baja por el arbol
 *       hasta una hoja y devuelve el animal adivinado junto con el camino recorrido.</li>
 *   <li><b>Aprendizaje incremental</b>: si el animal adivinado no era el correcto, sustituye la
 *       hoja fallida por un nodo interno cuya pregunta separa al animal nuevo del animal
 *       previamente adivinado. Las dos hojas nuevas son los dos animales.</li>
 *   <li><b>Inspeccion</b>: recorridos y metricas de forma (altura, hojas, preguntas, equilibrio).</li>
 * </ul>
 *
 * <p>Complejidad: el recorrido es O(h) con h la altura del arbol (O(log n) si esta equilibrado,
 * O(n) si degenera en lista). El aprendizaje es O(1) salvo la comprobacion de duplicados, O(n).</p>
 */
public class DecisionTree {

    /**
     * Fuente de respuestas Si/No. Permite desacoplar el arbol de la consola: en los tests se
     * implementa con una lista de respuestas predefinidas, en produccion con {@code System.in}.
     */
    @FunctionalInterface
    public interface Answerer {
        /**
         * @param question texto de la pregunta
         * @return {@code true} para "si", {@code false} para "no"
         */
        boolean ask(String question);
    }

    /** Resultado de un recorrido completo del arbol. */
    public static final class Guess {
        private final Node leaf;
        private final String animal;
        private final List<String> questions;
        private final List<Boolean> answers;

        Guess(Node leaf, List<String> questions, List<Boolean> answers) {
            this.leaf = leaf;
            this.animal = leaf.getAnimal();
            this.questions = Collections.unmodifiableList(questions);
            this.answers = Collections.unmodifiableList(answers);
        }

        public Node getLeaf() {
            return leaf;
        }

        public String getAnimal() {
            return animal;
        }

        /** @return preguntas formuladas, en orden. */
        public List<String> getQuestions() {
            return questions;
        }

        /** @return respuestas dadas, en el mismo orden que {@link #getQuestions()}. */
        public List<Boolean> getAnswers() {
            return answers;
        }

        public int getQuestionCount() {
            return questions.size();
        }
    }

    /** Metrica de forma del arbol, usada en el informe del experimento. */
    public static final class Shape {
        private final int animals;
        private final int questions;
        private final int totalNodes;
        private final int height;
        private final double averageDepth;
        private final double idealDepth;
        private final double balance;
        private final int duplicateQuestions;

        Shape(int animals, int questions, int totalNodes, int height, double averageDepth,
              int duplicateQuestions) {
            this.animals = animals;
            this.questions = questions;
            this.totalNodes = totalNodes;
            this.height = height;
            this.averageDepth = averageDepth;
            this.duplicateQuestions = duplicateQuestions;
            this.idealDepth = animals <= 1 ? 0 : Math.ceil(log2(animals));
            // 1.0 = perfectamente equilibrado; cerca de 0 = degenerado en lista
            this.balance = idealDepth == 0 ? 1.0 : idealDepth / Math.max(1.0, height);
        }

        private static double log2(double x) {
            return Math.log(x) / Math.log(2.0);
        }

        public int getAnimals() {
            return animals;
        }

        public int getQuestions() {
            return questions;
        }

        public int getTotalNodes() {
            return totalNodes;
        }

        public int getHeight() {
            return height;
        }

        /** @return profundidad media de las hojas (preguntas medias por partida si el juego es justo). */
        public double getAverageDepth() {
            return averageDepth;
        }

        /** @return altura minima teorica de un arbol binario con esta cantidad de hojas. */
        public double getIdealDepth() {
            return idealDepth;
        }

        /** @return altura ideal / altura real, en (0, 1]. */
        public double getBalance() {
            return balance;
        }

        /**
         * @return cantidad de preguntas cuyo texto ya aparecia en otro nodo del arbol; un valor alto
         *         indica aprendizaje redundante (preguntas que no anaden informacion).
         */
        public int getDuplicateQuestions() {
            return duplicateQuestions;
        }
    }

    private Node root;

    /** Constructor vacio requerido por Gson. */
    public DecisionTree() {
    }

    public DecisionTree(Node root) {
        this.root = Objects.requireNonNull(root, "root");
    }

    public Node getRoot() {
        return root;
    }

    public void setRoot(Node root) {
        this.root = root;
    }

    // ------------------------------------------------------------------
    // Recorrido
    // ------------------------------------------------------------------

    /**
     * Recorre el arbol formulando preguntas hasta alcanzar una hoja.
     *
     * @param answerer fuente de respuestas del usuario
     * @return el animal adivinado, con el camino seguido
     */
    public Guess guess(Answerer answerer) {
        Objects.requireNonNull(answerer, "answerer");
        ensureRoot();
        List<String> questions = new ArrayList<>();
        List<Boolean> answers = new ArrayList<>();
        Node current = root;
        while (!current.isLeaf()) {
            String q = current.getQuestion();
            questions.add(q);
            boolean yes = answerer.ask(q);
            answers.add(yes);
            current = yes ? current.getYesChild() : current.getNoChild();
        }
        return new Guess(current, questions, answers);
    }

    /**
     * Recorre el arbol con un camino fijo de respuestas (util para pruebas y para el experimento).
     *
     * @param path respuestas en orden; si se agotan se asume "no" (rama izquierda del criterio)
     * @return el animal adivinado
     */
    public Guess guessWithPath(List<Boolean> path) {
        int[] index = {0};
        return guess(q -> {
            boolean value = index[0] < path.size() ? path.get(index[0]) : false;
            index[0]++;
            return value;
        });
    }

    // ------------------------------------------------------------------
    // Aprendizaje incremental
    // ------------------------------------------------------------------

    /**
     * Aprende un animal nuevo sustituyendo la hoja fallida por un nodo interno.
     *
     * <pre>
     *   Antes:            Despues:
     *     (hoja A)          pregunta NUEVA
     *                      /              \
     *             (nuevo animal)      (hoja A)
     * </pre>
     *
     * La rama "si" conduce al animal nuevo cuando el usuario responde que si a la pregunta
     * distintiva; la rama "no" conserva el animal que el sistema habia adivinado.
     *
     * @param failedLeaf  hoja que el sistema adivino y que resulto incorrecta (debe pertenecer al arbol)
     * @param newAnimal   animal que el usuario penso
     * @param newQuestion pregunta que distingue al animal nuevo del adivinado
     * @param yesForNew   {@code true} si la respuesta correcta a la pregunta es "si" para el animal nuevo
     * @throws IllegalArgumentException si los datos no son validos
     */
    public void learn(Node failedLeaf, String newAnimal, String newQuestion, boolean yesForNew) {
        Objects.requireNonNull(failedLeaf, "failedLeaf");
        String animal = normalizeName(newAnimal);
        String question = normalizeQuestion(newQuestion);
        if (animal.isEmpty()) {
            throw new IllegalArgumentException("El nombre del animal no puede estar vacio");
        }
        if (question.isEmpty()) {
            throw new IllegalArgumentException("La pregunta no puede estar vacia");
        }
        if (!failedLeaf.isLeaf()) {
            throw new IllegalArgumentException("Solo se puede refinar una hoja, no un nodo interno");
        }
        if (containsAnimal(animal)) {
            throw new IllegalArgumentException("El animal ya existe en la base: " + animal);
        }
        if (failedLeaf.getAnimal().equalsIgnoreCase(animal)) {
            throw new IllegalArgumentException("El animal nuevo debe ser distinto del adivinado");
        }

        String previousAnimal = failedLeaf.getAnimal();
        Node newLeaf = Node.leaf(animal);
        Node oldLeaf = Node.leaf(previousAnimal);

        // Transformacion in situ: la hoja pasa a ser un nodo interno.
        failedLeaf.setAnimal(null);
        failedLeaf.setQuestion(question);
        if (yesForNew) {
            failedLeaf.setYesChild(newLeaf);
            failedLeaf.setNoChild(oldLeaf);
        } else {
            failedLeaf.setYesChild(oldLeaf);
            failedLeaf.setNoChild(newLeaf);
        }
        reindex();
    }

    /**
     * Version de conveniencia: busca la hoja por nombre de animal y la refina.
     *
     * @return {@code true} si la hoja existia y se aprendio el animal nuevo
     */
    public boolean learnByAnimalName(String guessedAnimal, String newAnimal, String newQuestion, boolean yesForNew) {
        Node leaf = findLeaf(guessedAnimal);
        if (leaf == null) {
            return false;
        }
        learn(leaf, newAnimal, newQuestion, yesForNew);
        return true;
    }

    // ------------------------------------------------------------------
    // Consultas
    // ------------------------------------------------------------------

    /** @return cantidad de animales (hojas) de la base. */
    public int animalCount() {
        return root == null ? 0 : root.countLeaves();
    }

    /** @return cantidad de preguntas (nodos internos) de la base. */
    public int questionCount() {
        return root == null ? 0 : root.countQuestions();
    }

    /** @return cantidad total de nodos. */
    public int nodeCount() {
        return root == null ? 0 : root.size();
    }

    /** @return altura del arbol. */
    public int height() {
        return root == null ? 0 : root.height();
    }

    /** @return todas las hojas, en recorrido en profundidad (si antes que no). */
    public List<Node> leaves() {
        List<Node> out = new ArrayList<>();
        collectLeaves(root, out);
        return out;
    }

    private void collectLeaves(Node node, List<Node> out) {
        if (node == null) {
            return;
        }
        if (node.isLeaf()) {
            out.add(node);
            return;
        }
        collectLeaves(node.getYesChild(), out);
        collectLeaves(node.getNoChild(), out);
    }

    /** @return nombres de los animales de la base, ordenados alfabeticamente. */
    public List<String> animalNames() {
        List<String> names = new ArrayList<>();
        for (Node leaf : leaves()) {
            names.add(leaf.getAnimal());
        }
        Collections.sort(names, String.CASE_INSENSITIVE_ORDER);
        return names;
    }

    /** @return la hoja del animal indicado, o {@code null}. */
    public Node findLeaf(String animalName) {
        return root == null ? null : root.findLeaf(animalName);
    }

    /** @return {@code true} si el animal ya esta en la base. */
    public boolean containsAnimal(String animalName) {
        return findLeaf(animalName) != null;
    }

    /** @return metricas de forma del arbol. */
    public Shape shape() {
        if (root == null) {
            return new Shape(0, 0, 0, 0, 0.0, 0);
        }
        List<Node> leaves = leaves();
        double total = 0;
        for (Node leaf : leaves) {
            total += depthOf(leaf);
        }
        double avg = leaves.isEmpty() ? 0 : total / leaves.size();
        return new Shape(animalCount(), questionCount(), nodeCount(), height(), avg,
                duplicateQuestionCount());
    }

    /**
     * Cuenta las preguntas repetidas: nodos internos cuyo texto ya aparecia antes en el arbol.
     *
     * @return cantidad de repeticiones
     */
    public int duplicateQuestionCount() {
        List<String> seen = new ArrayList<>();
        collectQuestions(root, seen);
        int total = seen.size();
        int distinct = (int) seen.stream().map(String::toLowerCase).distinct().count();
        return total - distinct;
    }

    private void collectQuestions(Node node, List<String> out) {
        if (node == null || node.isLeaf()) {
            return;
        }
        out.add(node.getQuestion());
        collectQuestions(node.getYesChild(), out);
        collectQuestions(node.getNoChild(), out);
    }

    /** @return profundidad de una hoja contada desde la raiz, o -1 si no pertenece al arbol. */
    public int depthOf(Node target) {
        return depthOf(root, target, 0);
    }

    private int depthOf(Node current, Node target, int depth) {
        if (current == null) {
            return -1;
        }
        if (current == target) {
            return depth;
        }
        int inYes = depthOf(current.getYesChild(), target, depth + 1);
        if (inYes >= 0) {
            return inYes;
        }
        return depthOf(current.getNoChild(), target, depth + 1);
    }

    /**
     * Comprueba la integridad estructural del arbol.
     *
     * @return lista de problemas encontrados (vacia si el arbol es valido)
     */
    public List<String> validate() {
        List<String> problems = new ArrayList<>();
        if (root == null) {
            problems.add("El arbol no tiene raiz");
            return problems;
        }
        validateNode(root, "raiz", problems, new ArrayList<>());
        return problems;
    }

    private void validateNode(Node node, String path, List<String> problems, List<String> seenAnimals) {
        if (node.isLeaf()) {
            if (node.getAnimal() == null || node.getAnimal().trim().isEmpty()) {
                problems.add("Hoja sin animal en " + path);
            } else if (seenAnimals.contains(node.getAnimal().toLowerCase())) {
                problems.add("Animal duplicado '" + node.getAnimal() + "' en " + path);
            } else {
                seenAnimals.add(node.getAnimal().toLowerCase());
            }
            return;
        }
        if (node.getQuestion() == null || node.getQuestion().trim().isEmpty()) {
            problems.add("Nodo interno sin pregunta en " + path);
        }
        if (node.getYesChild() == null || node.getNoChild() == null) {
            problems.add("Nodo interno con un solo hijo en " + path);
            return;
        }
        validateNode(node.getYesChild(), path + " > si", problems, seenAnimals);
        validateNode(node.getNoChild(), path + " > no", problems, seenAnimals);
    }

    // ------------------------------------------------------------------
    // Presentacion
    // ------------------------------------------------------------------

    /**
     * Dibuja el arbol en ASCII con conectores de arbol.
     *
     * <pre>
     * [P] ¿Vive en el agua?
     * |-- SI: ¿Es un mamifero marino?
     * |         |-- SI: ...
     * |         +-- NO: ...
     * +-- NO: ¿Vuela?
     * </pre>
     *
     * @return texto listo para imprimir en consola
     */
    public String toAscii() {
        if (root == null) {
            return "(arbol vacio)";
        }
        StringBuilder sb = new StringBuilder();
        sb.append(root.isLeaf() ? "[S] " + root.getAnimal() : "[P] " + root.getQuestion()).append('\n');
        renderChildren(root, "", sb);
        return sb.toString();
    }

    private void renderChildren(Node node, String prefix, StringBuilder sb) {
        if (node.isLeaf()) {
            return;
        }
        Node yes = node.getYesChild();
        Node no = node.getNoChild();

        // Rama SI (primera)
        sb.append(prefix).append("|-- SI: ").append(describeShort(yes)).append('\n');
        renderChildren(yes, prefix + "|       ", sb);

        // Rama NO (ultima)
        sb.append(prefix).append("+-- NO: ").append(describeShort(no)).append('\n');
        renderChildren(no, prefix + "        ", sb);
    }

    private String describeShort(Node node) {
        return node.isLeaf() ? "[" + node.getAnimal() + "]" : node.getQuestion();
    }

    /**
     * Listado indentado (sangria de 2 espacios por nivel), mas legible que el ASCII para arboles
     * grandes.
     *
     * @return representacion jerarquica del arbol
     */
    public String toIndented() {
        StringBuilder sb = new StringBuilder();
        renderIndented(root, 0, sb);
        return sb.toString();
    }

    private void renderIndented(Node node, int level, StringBuilder sb) {
        if (node == null) {
            return;
        }
        for (int i = 0; i < level; i++) {
            sb.append("  ");
        }
        sb.append(node.isLeaf() ? "- " + node.getAnimal() : "- " + node.getQuestion()).append('\n');
        renderIndented(node.getYesChild(), level + 1, sb);
        renderIndented(node.getNoChild(), level + 1, sb);
    }

    /**
     * Recorre el arbol y asigna ids estables a los nodos (se usan al guardar y al depurar).
     */
    public void reindex() {
        if (root != null) {
            root.setId("n1");
            reindexChildren(root, 1);
        }
    }

    private int reindexChildren(Node node, int counter) {
        if (node.isLeaf()) {
            return counter;
        }
        counter++;
        node.getYesChild().setId("n" + counter);
        counter = reindexChildren(node.getYesChild(), counter);
        counter++;
        node.getNoChild().setId("n" + counter);
        return reindexChildren(node.getNoChild(), counter);
    }

    private void ensureRoot() {
        if (root == null) {
            throw new IllegalStateException("El arbol no tiene raiz: la base de conocimiento esta vacia");
        }
    }

    // ------------------------------------------------------------------
    // Utilidades de normalizacion
    // ------------------------------------------------------------------

    /**
     * Normaliza el nombre de un animal: recorta espacios, colapsa espacios repetidos y pasa a
     * minusculas (la base trabaja en minusculas para evitar duplicados por mayusculas).
     */
    public static String normalizeName(String raw) {
        if (raw == null) {
            return "";
        }
        return raw.trim().replaceAll("\\s+", " ").toLowerCase();
    }

    /**
     * Normaliza el texto de una pregunta: recorta, colapsa espacios y garantiza los signos de
     * interrogacion inicial y final.
     */
    public static String normalizeQuestion(String raw) {
        if (raw == null) {
            return "";
        }
        String q = raw.trim().replaceAll("\\s+", " ");
        if (q.isEmpty()) {
            return "";
        }
        // Quitar comillas decorativas que el usuario pueda haber escrito
        q = q.replaceAll("^[\"']|[\"']$", "");
        q = q.trim();
        if (!q.startsWith("¿") && !q.startsWith("?") && !q.startsWith("¡")) {
            q = "¿" + q;
        }
        if (!q.endsWith("?")) {
            if (q.endsWith(".") || q.endsWith("!") || q.endsWith(":")) {
                q = q.substring(0, q.length() - 1);
            }
            q = q + "?";
        }
        return q;
    }
}
