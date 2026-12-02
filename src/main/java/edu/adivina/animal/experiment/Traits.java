package edu.adivina.animal.experiment;

import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Vocabulario de rasgos y traduccion pregunta &lt;-&gt; rasgo.
 *
 * <p>El arbol almacena preguntas en lenguaje natural; el oraculo simulado razona con rasgos
 * booleanos. Esta clase hace de puente: cada pregunta del juego corresponde a un unico rasgo.
 * Se incluyen las 19 preguntas de la base inicial y el vocabulario adicional que el simulador
 * puede usar para generar preguntas nuevas.</p>
 *
 * <p>{@link #TRAITS} esta ordenado de lo general a lo especifico: al aprender, el simulador
 * prefiere los primeros rasgos, lo que produce arboles menos degenerados.</p>
 */
public final class Traits {

    /** Rasgos disponibles, del mas general al mas especifico. */
    public static final List<String> TRAITS = Collections.unmodifiableList(Arrays.asList(
            "acuatico",
            "vuela",
            "mamifero",
            "marino",
            "cuadrupedo",
            "ave",
            "domestico",
            "compania",
            "escamas",
            "felino",
            "pelo",
            "grande",
            "rumiante",
            "trompa",
            "cuello_largo",
            "melena",
            "ladra",
            "ave_rapaz",
            "frio",
            "renacuajo",
            "salta",
            "nocturno",
            "ocho_brazos",
            "caparazon",
            "pez",
            "pez_grande",
            "seis_patas",
            "colmillos",
            "manchas",
            "venenoso",
            "plumas"
    ));

    private static final Map<String, String> QUESTION_TO_TRAIT = new LinkedHashMap<>();

    static {
        // Preguntas de la base inicial
        put("acuatico", "¿Vive en el agua?");
        put("marino", "¿Es un mamifero marino?");
        put("grande", "¿Es mucho mas grande que una persona?");
        put("ocho_brazos", "¿Tiene ocho brazos?");
        put("caparazon", "¿Tiene caparazon?");
        put("pez_grande", "¿Es un pez grande con dientes afilados?");
        put("vuela", "¿Vuela?");
        put("mamifero", "¿Es un mamifero?");
        put("ave_rapaz", "¿Es un ave rapaz?");
        put("escamas", "¿Tiene el cuerpo cubierto de escamas secas y se arrastra sin patas?");
        put("cuadrupedo", "¿Tiene cuatro patas y es un mamifero?");
        put("trompa", "¿Tiene trompa?");
        put("cuello_largo", "¿Tiene el cuello muy largo?");
        put("felino", "¿Es un felino?");
        put("melena", "¿Tiene melena?");
        put("compania", "¿Es un animal de compania?");
        put("ladra", "¿Ladra?");
        put("ave", "¿Es un ave?");
        put("plumas", "¿Tiene plumas?");
        put("frio", "¿Vive en zonas muy frias y nada en el mar?");

        // Vocabulario adicional para el aprendizaje
        put("pelo", "¿Tiene el cuerpo cubierto de pelo?");
        put("domestico", "¿Es un animal domestico de granja?");
        put("rumiante", "¿Es un rumiante?");
        put("salta", "¿Se desplaza saltando?");
        put("nocturno", "¿Es un animal nocturno?");
        put("pez", "¿Es un pez?");
        put("seis_patas", "¿Tiene seis patas?");
        put("colmillos", "¿Tiene colmillos largos?");
        put("manchas", "¿Tiene manchas en el pelaje?");
        put("venenoso", "¿Es venenoso?");
    }

    private static void put(String trait, String question) {
        QUESTION_TO_TRAIT.put(question.toLowerCase(), trait);
    }

    private Traits() {
    }

    /** @return pregunta natural asociada al rasgo. */
    public static String questionFor(String trait) {
        for (Map.Entry<String, String> e : QUESTION_TO_TRAIT.entrySet()) {
            if (e.getValue().equals(trait)) {
                return e.getKey();
            }
        }
        return "¿Tiene el rasgo " + trait + "?";
    }

    /**
     * Traduce una pregunta del arbol a un rasgo.
     *
     * @param question pregunta en lenguaje natural
     * @return el rasgo o {@code null} si la pregunta no pertenece al vocabulario
     */
    public static String traitFor(String question) {
        if (question == null) {
            return null;
        }
        String key = question.trim().toLowerCase();
        String direct = QUESTION_TO_TRAIT.get(key);
        if (direct != null) {
            return direct;
        }
        // Heuristica por palabras clave, por si el usuario aprende una variante.
        if (key.contains("vive en el agua")) {
            return "acuatico";
        }
        if (key.contains("mamifero marino")) {
            return "marino";
        }
        if (key.contains("vuela")) {
            return "vuela";
        }
        if (key.contains("ave rapaz")) {
            return "ave_rapaz";
        }
        if (key.contains("es un ave")) {
            return "ave";
        }
        if (key.contains("es un felino")) {
            return "felino";
        }
        if (key.contains("es un mamifero")) {
            return "mamifero";
        }
        if (key.contains("cuatro patas")) {
            return "cuadrupedo";
        }
        if (key.contains("ocho brazos")) {
            return "ocho_brazos";
        }
        if (key.contains("caparazon")) {
            return "caparazon";
        }
        if (key.contains("escamas")) {
            return "escamas";
        }
        if (key.contains("trompa")) {
            return "trompa";
        }
        if (key.contains("cuello")) {
            return "cuello_largo";
        }
        if (key.contains("melena")) {
            return "melena";
        }
        if (key.contains("ladra")) {
            return "ladra";
        }
        if (key.contains("compania")) {
            return "compania";
        }
        if (key.contains("frias")) {
            return "frio";
        }
        if (key.contains("renacuajo")) {
            return "renacuajo";
        }
        if (key.contains("pelo")) {
            return "pelo";
        }
        if (key.contains("cuernos") || key.contains("astas")) {
            return "cuernos";
        }
        if (key.contains("rumiante")) {
            return "rumiante";
        }
        if (key.contains("saltando")) {
            return "salta";
        }
        if (key.contains("nocturno")) {
            return "nocturno";
        }
        if (key.contains("venenoso")) {
            return "venenoso";
        }
        if (key.contains("mas grande")) {
            return "grande";
        }
        return null;
    }
}
