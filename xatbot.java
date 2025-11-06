package digitalitzacio;

import java.net.http.*;
import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

public class xatbot {

    // Definición de variables
    public static final String RESET = "\u001B[0m";
    public static final String ROJO = "\u001B[31m";
    public static final String VERDE = "\u001B[32m";
    public static final String AMARILLO = "\u001B[33m";
    public static final String CYAN = "\u001B[36m";

    private static String apiKey = "INTRODUIR CLAU CHATGPT";
    private static String model = "gpt-3.5-turbo";
    private static double temperature = 0.7;
    private static String systemRole = "assistant"; // Rol inicial del sistema

    // Memoria de sesión en una array
    private static final List<Message> chatHistory = new ArrayList<>();

    public static void main(String[] args) throws Exception {
        if (apiKey == null) {
            System.err.println(ROJO + "❌ Debes definir la variable de entorno OPENAI_API_KEY." + RESET);
            return;
        }

        Scanner scanner = new Scanner(System.in);
        HttpClient client = HttpClient.newHttpClient();

        // Configuración inicial
        inicializarConfiguracion(scanner);

        System.out.println(VERDE + "🤖 ChatGPT Console Bot iniciado." + RESET);
        System.out.println(VERDE + "Comandos: -config para cambiar modelo, rol o creatividad, -exit para salir.\n" + RESET);

        // Inicia el bucle de la conversación
        String userInput=null;
        do {
            System.out.print(AMARILLO + "Tú: " + RESET);
            userInput = scanner.nextLine().trim();

            

            if (userInput.equalsIgnoreCase("-config")) {
                configurarSesion(scanner);
                continue;
            }

            // Añadir mensaje del usuario a la memoria
            chatHistory.add(new Message("user", userInput));

            // Construir JSON con toda la memoria de sesión
            String jsonRequest = buildJson(model, temperature, chatHistory, systemRole);

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create("https://api.openai.com/v1/chat/completions"))
                    .header("Content-Type", "application/json")
                    .header("Authorization", "Bearer " + apiKey)
                    .POST(HttpRequest.BodyPublishers.ofString(jsonRequest))
                    .build();

            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
            String body = response.body();

            if (response.statusCode() != 200) {
                System.out.println(ROJO + "❌ Error HTTP " + response.statusCode() + ": " + body + RESET);
                continue;
            }

            String reply = extractReply(body);
            System.out.println(CYAN + "ChatGPT: " + RESET + reply + "\n");

            // Añadir respuesta de ChatGPT a la memoria
            chatHistory.add(new Message("assistant", reply));
        } while (!userInput.equalsIgnoreCase("-exit"));
        // Cuando ejecutas -exit cierra el bucle
            

        scanner.close();
    }

    // Configuración inicial al iniciar el programa
    private static void inicializarConfiguracion(Scanner scanner) {
        System.out.println(VERDE + "⚙️ Configuración inicial de la sesión:" + RESET);

        System.out.print("👉 Modelo (actual: " + model + "): ");
        String newModel = scanner.nextLine().trim();
        if (!newModel.isEmpty()) model = newModel;

        System.out.print("👉 Rol del sistema (por ejemplo: 'assistant', 'professor', 'support technician'): ");
        String role = scanner.nextLine().trim();
        if (!role.isEmpty()) systemRole = role;

        System.out.print("👉 Creatividad (0.0 a 1.0, actual: " + temperature + "): ");
        try {
            double newTemp = Double.parseDouble(scanner.nextLine().trim());
            if (newTemp >= 0 && newTemp <= 1) temperature = newTemp;
        } catch (NumberFormatException e) {
            System.out.println(ROJO + "❗ Valor no válido, se mantiene el actual." + RESET);
        }

        System.out.println(VERDE + "✅ Configuración inicial: modelo=" + model + ", rol=" + systemRole + ", creatividad=" + temperature + "\n" + RESET);
    }

    // Configuración durante la sesión (-config)
    private static void configurarSesion(Scanner scanner) {
        System.out.println(VERDE + "⚙️ Configuración de la sesión:" + RESET);

        System.out.print("👉 Nuevo modelo (actual: " + model + "): ");
        String newModel = scanner.nextLine().trim();
        if (!newModel.isEmpty()) model = newModel;

        System.out.print("👉 Nuevo rol del sistema (actual: " + systemRole + "): ");
        String role = scanner.nextLine().trim();
        if (!role.isEmpty()) systemRole = role;

        System.out.print("👉 Nueva creatividad (0.0 a 1.0, actual: " + temperature + "): ");
        try {
            double newTemp = Double.parseDouble(scanner.nextLine().trim());
            if (newTemp >= 0 && newTemp <= 1) temperature = newTemp;
        } catch (NumberFormatException e) {
            System.out.println(ROJO + "❗ Valor no válido, se mantiene el actual." + RESET);
        }

        System.out.println(VERDE + "✅ Configuración actual: modelo=" + model + ", rol=" + systemRole + ", creatividad=" + temperature + "\n" + RESET);
    }

    // Construye JSON con toda la sesión y rol del sistema
    private static String buildJson(String model, double temp, List<Message> history, String systemRole) {
        StringBuilder sb = new StringBuilder();
        sb.append("{\"model\":\"").append(model).append("\",");
        sb.append("\"temperature\":").append(temp).append(",");
        sb.append("\"messages\":[");
        // Mensaje del sistema
        sb.append("{\"role\":\"system\",\"content\":\"").append(escapeForJson(systemRole)).append("\"}");
        if (!history.isEmpty()) sb.append(",");
        // Mensajes de usuario y asistente
        for (int i = 0; i < history.size(); i++) {
            Message m = history.get(i);
            sb.append("{\"role\":\"").append(m.role).append("\",\"content\":\"").append(escapeForJson(m.content)).append("\"}");
            if (i < history.size() - 1) sb.append(",");
        }
        sb.append("]}");
        return sb.toString();
    }

    private static String escapeForJson(String text) {
        return text.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n").replace("\r", "\\r");
    }

    private static String extractReply(String json) {
        int idx = json.indexOf("\"content\":");
        if (idx == -1) return "(sin respuesta)";
        int start = json.indexOf('"', idx + 10);
        int end = json.indexOf('"', start + 1);
        if (start == -1 || end == -1) return "(sin respuesta)";
        return json.substring(start + 1, end).replace("\\n", "\n").replace("\\\"", "\"");
    }

    // Clase interna para almacenar mensajes
    private static class Message {
        String role;
        String content;

        Message(String role, String content) {
            this.role = role;
            this.content = content;
        }
    }
}
