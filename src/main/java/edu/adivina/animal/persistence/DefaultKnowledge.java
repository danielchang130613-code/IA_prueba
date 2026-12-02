package edu.adivina.animal.persistence;

import edu.adivina.animal.model.DecisionTree;
import edu.adivina.animal.model.Node;

/**
 * Base de conocimiento inicial: 20 animales organizados en una jerarquia logica
 * medio -> locomocion -> clase -> rasgo distintivo -> animal.
 *
 * <p>Se construye en codigo (y no solo leyendo un archivo) para que el proyecto funcione aunque el
 * archivo de datos falte o este corrupto: en ese caso se regenera esta base por defecto.</p>
 *
 * <p>Inventario (20 animales, sin duplicados):</p>
 * <pre>
 *   Acuaticos (7):   ballena, delfin, pinguino, pulpo, tortuga marina, tiburon, pez payaso
 *   Voladores (3):   murcielago, aguila, mariposa
 *   Reptil (1):      serpiente
 *   Mamiferos (7):   elefante, jirafa, leon, tigre, perro, gato, caballo
 *   Ave terrestre(1): avestruz
 *   Anfibio (1):     rana
 * </pre>
 *
 * <p>La forma del arbol (20 hojas, altura 6) se mide en tiempo de ejecucion con
 * {@link DecisionTree#shape()} y es la linea base del experimento de aprendizaje incremental.</p>
 */
public final class DefaultKnowledge {

    private DefaultKnowledge() {
    }

    /**
     * Construye el arbol inicial por defecto.
     *
     * @return arbol de decision con 20 animales y preguntas de Si/No
     */
    public static DecisionTree buildTree() {
        // ---------------- Rama acuatica (7 animales) ----------------
        // Dentro del agua se distingue primero mamifero marino / ave / resto.
        Node aquatic = Node.question("¿Es un mamifero marino?",
                // Mamiferos marinos: ballena y delfin
                Node.question("¿Es mucho mas grande que una persona?",
                        Node.leaf("ballena"),
                        Node.leaf("delfin")),
                Node.question("¿Es un ave?",
                        // Aves acuaticas: pinguino
                        Node.leaf("pinguino"),
                        // Resto de animales acuaticos
                        Node.question("¿Tiene ocho brazos?",
                                Node.leaf("pulpo"),
                                Node.question("¿Tiene caparazon?",
                                        Node.leaf("tortuga marina"),
                                        Node.question("¿Es un pez grande con dientes afilados?",
                                                Node.leaf("tiburon"),
                                                Node.leaf("pez payaso"))))));

        // ---------------- Rama de mamiferos terrestres (7 animales) ----------------
        Node landMammals = Node.question("¿Tiene trompa?",
                Node.leaf("elefante"),
                Node.question("¿Tiene el cuello muy largo?",
                        Node.leaf("jirafa"),
                        Node.question("¿Es un felino?",
                                Node.question("¿Tiene melena?",
                                        Node.leaf("leon"),
                                        Node.leaf("tigre")),
                                Node.question("¿Es un animal de compania?",
                                        Node.question("¿Ladra?",
                                                Node.leaf("perro"),
                                                Node.leaf("gato")),
                                        Node.leaf("caballo")))));

        // ---------------- Rama terrestre no voladora ----------------
        Node terrestrial = Node.question("¿Tiene el cuerpo cubierto de escamas secas y se arrastra sin patas?",
                Node.leaf("serpiente"),
                Node.question("¿Tiene plumas?",
                        // Avestruz: ave que no vuela y vive en tierra
                        Node.leaf("avestruz"),
                        Node.question("¿Tiene cuatro patas y es un mamifero?",
                                landMammals,
                                Node.leaf("rana"))));

        // ---------------- Rama de animales voladores (3 animales) ----------------
        Node flying = Node.question("¿Es un mamifero?",
                Node.leaf("murcielago"),
                Node.question("¿Es un ave rapaz?",
                        Node.leaf("aguila"),
                        Node.leaf("mariposa")));

        // ---------------- Raiz ----------------
        Node root = Node.question("¿Vive en el agua?",
                aquatic,
                Node.question("¿Vuela?",
                        flying,
                        terrestrial));

        DecisionTree tree = new DecisionTree(root);
        tree.reindex();
        return tree;
    }

    /**
     * @return cantidad de animales de la base inicial por defecto
     */
    public static int defaultAnimalCount() {
        return buildTree().animalCount();
    }
}
