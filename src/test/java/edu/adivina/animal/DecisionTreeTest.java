package edu.adivina.animal;

import edu.adivina.animal.model.DecisionTree;
import edu.adivina.animal.model.Node;
import edu.adivina.animal.persistence.DefaultKnowledge;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Pruebas del modelo: recorrido Si/No, estructura del arbol inicial e insercion de animales nuevos.
 */
class DecisionTreeTest {

    @Test
    @DisplayName("La base inicial tiene 20 animales distintos y un arbol valido")
    void defaultTreeHasTwentyAnimals() {
        DecisionTree tree = DefaultKnowledge.buildTree();
        assertEquals(20, tree.animalCount());
        List<String> names = tree.animalNames();
        assertEquals(20, names.stream().distinct().count());
        assertTrue(names.contains("pulpo"));
        assertTrue(names.contains("aguila"));
        assertTrue(names.contains("ballena"));
        assertTrue(tree.validate().isEmpty(), "Problemas: " + tree.validate());
    }

    @Test
    @DisplayName("guessWithPath recorre las ramas Si y No correctamente")
    void traversalFollowsYesAndNoBranches() {
        Node yes = Node.leaf("si");
        Node no = Node.leaf("no");
        DecisionTree tree = new DecisionTree(Node.question("¿Prueba?", yes, no));

        DecisionTree.Guess gYes = tree.guessWithPath(Collections.singletonList(true));
        assertEquals("si", gYes.getAnimal());
        assertEquals(1, gYes.getQuestionCount());

        DecisionTree.Guess gNo = tree.guessWithPath(Collections.singletonList(false));
        assertEquals("no", gNo.getAnimal());
        assertSame(no, gNo.getLeaf());
    }

    @Test
    @DisplayName("El recorrido registra las preguntas en orden y no repite hojas")
    void traversalRecordsQuestions() {
        DecisionTree tree = DefaultKnowledge.buildTree();
        List<String> preguntas = new ArrayList<>();
        DecisionTree.Guess guess = tree.guess(q -> {
            preguntas.add(q);
            return false; // siempre "no": debe llegar a un animal valido sin excepciones
        });
        assertNotNull(guess.getAnimal());
        assertEquals(preguntas.size(), guess.getQuestionCount());
        for (String p : preguntas) {
            assertTrue(p.endsWith("?"), "La pregunta debe acabar en '?': " + p);
        }
    }

    @Test
    @DisplayName("Con el camino correcto se adivina el animal buscado")
    void guessReachesExpectedAnimal() {
        DecisionTree tree = DefaultKnowledge.buildTree();
        // Ramas: agua=si, mamifero marino=si, muy grande=no -> delfin
        DecisionTree.Guess guess = tree.guessWithPath(Arrays.asList(true, true, false));
        assertEquals("delfin", guess.getAnimal());
        assertEquals(3, guess.getQuestionCount());
    }

    @Test
    @DisplayName("learn inserta un nodo nuevo con dos hojas y conserva el animal anterior")
    void learnInsertsNodeWithTwoLeaves() {
        DecisionTree tree = new DecisionTree(Node.leaf("perro"));
        Node leaf = tree.getRoot();

        tree.learn(leaf, "gato", "¿Maúlla?", true);

        assertEquals(2, tree.animalCount());
        assertEquals(1, tree.questionCount());
        assertFalse(tree.getRoot().isLeaf());
        assertEquals("¿Maúlla?", tree.getRoot().getQuestion());
        assertEquals("gato", tree.getRoot().getYesChild().getAnimal());
        assertEquals("perro", tree.getRoot().getNoChild().getAnimal());
        assertEquals(2, tree.leaves().size());
    }

    @Test
    @DisplayName("Tras aprender, el arbol acierta el animal nuevo y el antiguo")
    void afterLearningBothAnimalsAreFound() {
        DecisionTree tree = new DecisionTree(Node.leaf("perro"));
        tree.learn(tree.getRoot(), "gato", "¿Maúlla?", true);

        // gato: respuesta "si" a la pregunta
        assertEquals("gato", tree.guessWithPath(Collections.singletonList(true)).getAnimal());
        // perro: respuesta "no"
        assertEquals("perro", tree.guessWithPath(Collections.singletonList(false)).getAnimal());
    }

    @Test
    @DisplayName("learn respeta la orientacion cuando el nuevo animal responde 'no'")
    void learnRespectsNoOrientation() {
        DecisionTree tree = new DecisionTree(Node.leaf("paloma"));
        tree.learn(tree.getRoot(), "murcielago", "¿Es un ave?", false);

        assertEquals("murcielago", tree.getRoot().getNoChild().getAnimal());
        assertEquals("paloma", tree.getRoot().getYesChild().getAnimal());
        assertEquals("murcielago", tree.guessWithPath(Collections.singletonList(false)).getAnimal());
    }

    @Test
    @DisplayName("El aprendizaje es incremental y repetible (varios niveles)")
    void repeatedLearningGrowsTheTree() {
        DecisionTree tree = new DecisionTree(Node.leaf("perro"));
        tree.learn(tree.getRoot(), "gato", "¿Maúlla?", true);

        Node catLeaf = tree.findLeaf("gato");
        assertNotNull(catLeaf);
        tree.learn(catLeaf, "lince", "¿Tiene manchas?", true);

        assertEquals(3, tree.animalCount());
        assertEquals(2, tree.questionCount());
        assertEquals(2, tree.height());
        assertEquals("lince", tree.guessWithPath(Arrays.asList(true, true)).getAnimal());
        assertEquals("perro", tree.guessWithPath(Arrays.asList(false)).getAnimal());
        assertTrue(tree.validate().isEmpty(), "Problemas: " + tree.validate());
    }

    @Test
    @DisplayName("learn rechaza animales duplicados, hojas invalidas y preguntas vacias")
    void learnValidatesInput() {
        DecisionTree tree = new DecisionTree(Node.leaf("perro"));
        Node leaf = tree.getRoot();

        assertThrows(IllegalArgumentException.class, () -> tree.learn(leaf, "perro", "¿Maúlla?", true));
        assertThrows(IllegalArgumentException.class, () -> tree.learn(leaf, "gato", "   ", true));
        assertThrows(IllegalArgumentException.class, () -> tree.learn(leaf, "  ", "¿Maúlla?", true));

        tree.learn(leaf, "gato", "¿Maúlla?", true);
        assertThrows(IllegalArgumentException.class, () -> tree.learn(tree.findLeaf("gato"), "perro", "¿X?", true));
    }

    @Test
    @DisplayName("El indice de forma calcula altura, media de profundidad y equilibrio")
    void shapeMeasuresTree() {
        DecisionTree balanced = new DecisionTree(Node.question("raiz", Node.leaf("a"), Node.leaf("b")));
        DecisionTree.Shape shape = balanced.shape();
        assertEquals(2, shape.getAnimals());
        assertEquals(1, shape.getQuestions());
        assertEquals(1, shape.getHeight());
        assertEquals(1.0, shape.getAverageDepth(), 1e-9);
        assertEquals(3, shape.getTotalNodes(), "raiz + 2 hojas");

        DecisionTree degenerate = new DecisionTree(Node.leaf("a"));
        degenerate.learn(degenerate.getRoot(), "b", "¿b?", false);
        degenerate.learn(degenerate.findLeaf("b"), "c", "¿c?", false);
        // Se sigue refinando siempre la hoja nueva "no": el arbol degenera en una lista.
        degenerate.learn(degenerate.findLeaf("c"), "d", "¿d?", false);
        degenerate.learn(degenerate.findLeaf("d"), "e", "¿e?", false);
        assertEquals(5, degenerate.animalCount());
        assertEquals(4, degenerate.height());
        assertTrue(degenerate.shape().getBalance() < 0.8,
                "Una cadena de 5 hojas debe puntuar peor que un arbol equilibrado; balance="
                        + degenerate.shape().getBalance());
    }

    @Test
    @DisplayName("normalizeQuestion anade los signos de interrogacion que falten")
    void normalizeQuestionAddsMarks() {
        assertEquals("¿Vuela?", DecisionTree.normalizeQuestion("Vuela"));
        assertEquals("¿vuela?", DecisionTree.normalizeQuestion("  vuela  "));
        assertEquals("¿Vuela?", DecisionTree.normalizeQuestion("¿Vuela?"));
        assertEquals("¿Vuela?", DecisionTree.normalizeQuestion("\"Vuela\""));
        assertEquals("¿Tiene cuatro patas?", DecisionTree.normalizeQuestion("¿Tiene   cuatro patas?"));
    }

    @Test
    @DisplayName("normalizeName recorta, colapsa espacios y pasa a minusculas")
    void normalizeNameWorks() {
        assertEquals("tortuga marina", DecisionTree.normalizeName("  Tortuga   Marina "));
        assertEquals("", DecisionTree.normalizeName(null));
    }

    @Test
    @DisplayName("El ASCII incluye todas las hojas del arbol")
    void asciiContainsAllLeaves() {
        DecisionTree tree = DefaultKnowledge.buildTree();
        String ascii = tree.toAscii();
        for (String animal : tree.animalNames()) {
            assertTrue(ascii.contains(animal), "Falta en ASCII: " + animal);
        }
        assertTrue(ascii.contains("|-- SI"), "Debe marcar la rama SI");
        assertTrue(ascii.contains("+-- NO"), "Debe marcar la rama NO");
    }

    @Test
    @DisplayName("depthOf devuelve -1 para nodos ajenos al arbol")
    void depthOfUnknownNode() {
        DecisionTree tree = new DecisionTree(Node.leaf("perro"));
        assertEquals(0, tree.depthOf(tree.getRoot()));
        assertEquals(-1, tree.depthOf(Node.leaf("ajeno")));
    }

    @Test
    @DisplayName("findLeaf y containsAnimal ignoran mayusculas")
    void findLeafIsCaseInsensitive() {
        DecisionTree tree = DefaultKnowledge.buildTree();
        assertNotNull(tree.findLeaf("PULPO"));
        assertTrue(tree.containsAnimal("Ballena"));
        assertNull(tree.findLeaf("unicornio"));
    }
}
