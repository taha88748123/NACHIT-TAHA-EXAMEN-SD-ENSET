package ma.enset.banking.chatbot;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;

/**
 * Micro-service d'assistant conversationnel.
 *
 * <p>L'assistant detecte la demande de l'utilisateur, selectionne l'outil MCP
 * expose par les services metier (beneficiaires et virements), l'execute via
 * le protocole MCP puis synthetise une reponse en langage naturel.</p>
 */
@SpringBootApplication
@EnableDiscoveryClient
public class ChatbotServiceApplication {
    public static void main(String[] args) {
        SpringApplication.run(ChatbotServiceApplication.class, args);
    }
}
