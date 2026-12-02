package edu.adivina.animal;

import edu.adivina.animal.logic.Game;
import edu.adivina.animal.model.DecisionTree;
import edu.adivina.animal.model.Node;
import edu.adivina.animal.persistence.DefaultKnowledge;
import edu.adivina.animal.stats.Statistics;
import edu.adivina.animal.ui.ConsoleIO;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Pruebas de integracion del bucle de juego con entrada/salida simulada.
 */
class GameTest {

    private static ConsoleIO ioWith(String input, ByteArrayOutputStream sink) {
        return new ConsoleIO(new ByteArrayInputStream(input.getBytes(StandardCharsets.UTF_8)),
                new PrintStream(sink, true, StandardCharsets.UTF_8));
    }

    @Test
    @DisplayName("Partida ganada: una respuesta, un acierto y ninguna modificacion del arbol")
    void winningGame() {
        DecisionTree tree = new DecisionTree(Node.question("¿Vuela?",
                Node.leaf("aguila"), Node.leaf("perro")));
        Statistics stats = new Statistics();
        ByteArrayOutputStream sink = new ByteArrayOutputStream();
        ConsoleIO io = ioWith("s\ns\n", sink);

        Game.Result result = new Game(tree, stats, io).play();

        assertEquals(Game.Outcome.HIT, result.getOutcome());
        assertEquals("aguila", result.getGuessedAnimal());
        assertEquals(1, result.getQuestions());
        assertEquals(1, stats.getHits());
        assertEquals(1, stats.getPlayed());
        assertEquals(2, tree.animalCount(), "Un acierto no debe modificar la base");
        assertTrue(sink.toString(StandardCharsets.UTF_8).contains("He ganado"));
    }

    @Test
    @DisplayName("Partida perdida: pide animal y pregunta, aprende y actualiza estadisticas")
    void losingGameLearns() {
        DecisionTree tree = new DecisionTree(Node.leaf("perro"));
        Statistics stats = new Statistics();
        ByteArrayOutputStream sink = new ByteArrayOutputStream();
        // ¿He acertado? -> n ; animal -> gato ; ¿Maúlla? -> si ; ¿para gato es si? -> s
        ConsoleIO io = ioWith("n\ngato\n¿Maúlla?\ns\n", sink);

        Game.Result result = new Game(tree, stats, io).play();

        assertEquals(Game.Outcome.MISS, result.getOutcome());
        assertTrue(result.learned());
        assertEquals(2, tree.animalCount());
        assertNotNull(tree.findLeaf("gato"));
        assertNotNull(tree.findLeaf("perro"));
        assertEquals(1, stats.getMisses());
        assertEquals(1, stats.getLearnedAnimals());
        assertEquals(0, stats.getHits());
    }

    @Test
    @DisplayName("Despues de aprender, la siguiente partida acierta el animal nuevo")
    void secondGameWinsAfterLearning() {
        DecisionTree tree = new DecisionTree(Node.leaf("perro"));
        Statistics stats = new Statistics();

        // Primera partida: falla y aprende "gato".
        ConsoleIO first = ioWith("n\ngato\n¿Maúlla?\ns\n", new ByteArrayOutputStream());
        new Game(tree, stats, first).play();

        // Segunda partida: el sistema pregunta ¿Maúlla? y el usuario responde "s"; luego confirma.
        ByteArrayOutputStream sink = new ByteArrayOutputStream();
        ConsoleIO second = ioWith("s\ns\n", sink);
        Game.Result result = new Game(tree, stats, second).play();

        assertEquals(Game.Outcome.HIT, result.getOutcome());
        assertEquals("gato", result.getGuessedAnimal());
        assertEquals(1, result.getQuestions());
        assertEquals(1, stats.getHits());
        assertEquals(1, stats.getMisses());
        assertEquals(2, stats.getPlayed());
        assertEquals(50.0, stats.hitRate(), 1e-9);
    }

    @Test
    @DisplayName("Un animal ya conocido no se duplica en la base")
    void alreadyKnownAnimalIsNotDuplicated() {
        DecisionTree tree = new DecisionTree(Node.leaf("perro"));
        Statistics stats = new Statistics();
        // Falla, pero el usuario dice "perro", que ya existe.
        ConsoleIO io = ioWith("n\nperro\n", new ByteArrayOutputStream());

        Game.Result result = new Game(tree, stats, io).play();

        assertEquals(Game.Outcome.MISS_ALREADY_KNOWN, result.getOutcome());
        assertEquals(1, tree.animalCount());
        assertEquals(0, stats.getLearnedAnimals());
        assertEquals(1, stats.getMisses());
    }

    @Test
    @DisplayName("Las respuestas invalidas se rechazan y el juego continua")
    void invalidYesNoIsReprompted() {
        DecisionTree tree = new DecisionTree(Node.question("¿Vuela?",
                Node.leaf("aguila"), Node.leaf("perro")));
        Statistics stats = new Statistics();
        // "x" no es valida -> se repite; luego "n" (perro) y "s" (acierto).
        ByteArrayOutputStream sink = new ByteArrayOutputStream();
        ConsoleIO io = ioWith("x\nn\ns\n", sink);

        Game.Result result = new Game(tree, stats, io).play();

        assertEquals(Game.Outcome.HIT, result.getOutcome());
        assertEquals("perro", result.getGuessedAnimal());
        assertTrue(sink.toString(StandardCharsets.UTF_8).contains("Respuesta no valida"));
    }

    @Test
    @DisplayName("La base inicial completa es jugable y siempre termina en una hoja")
    void defaultTreeIsPlayable() {
        DecisionTree tree = DefaultKnowledge.buildTree();
        Statistics stats = new Statistics();
        // Diez "no" seguidos: debe llegar a una hoja sin excepciones ni bucles infinitos.
        StringBuilder input = new StringBuilder();
        for (int i = 0; i < 10; i++) {
            input.append("n\n");
        }
        ConsoleIO io = ioWith(input.toString(), new ByteArrayOutputStream());
        Game.Result result = new Game(tree, stats, io).play();
        assertNotNull(result.getGuessedAnimal());
        assertTrue(tree.containsAnimal(result.getGuessedAnimal()));
    }
}
