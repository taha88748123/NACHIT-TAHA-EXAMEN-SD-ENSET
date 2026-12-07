package ma.enset.banking.chatbot;

import ma.enset.banking.common.dto.ChatRequest;
import ma.enset.banking.common.dto.ChatResponse;
import org.junit.jupiter.api.Test;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.ai.tool.definition.ToolDefinition;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Test d'integration de l'assistant : API REST + agent + outils MCP simules.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
@Import(ChatbotIntegrationTest.FakeMcpTools.class)
class ChatbotIntegrationTest {

    @Autowired
    private TestRestTemplate rest;

    @Test
    void should_answer_with_mcp_tools() {
        ResponseEntity<ChatResponse> response = rest.postForEntity(
                "/api/chat",
                new ChatRequest("Liste mes beneficiaires", null),
                ChatResponse.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody().answer()).contains("NACHIT");
        assertThat(response.getBody().toolsUsed()).contains("list_beneficiaries");
        assertThat(response.getBody().conversationId()).isNotBlank();
    }

    @Test
    void should_reject_blank_message() {
        ResponseEntity<String> response = rest.postForEntity(
                "/api/chat", new ChatRequest("   ", null), String.class);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @TestConfiguration
    static class FakeMcpTools {

        @Bean
        ToolCallbackProvider toolCallbackProvider() {
            ToolCallback listBeneficiaries = new ToolCallback() {
                @Override
                public ToolDefinition getToolDefinition() {
                    return ToolDefinition.builder()
                            .name("list_beneficiaries")
                            .description("Liste les beneficiaires")
                            .inputSchema("{\"type\":\"object\"}")
                            .build();
                }

                @Override
                public String call(String toolInput) {
                    return """
                            [{"id":"b1","nom":"NACHIT","prenom":"Taha",
                              "rib":"0117800000123456789012","typePersonne":"PHYSIQUE"}]
                            """;
                }
            };
            return () -> new ToolCallback[]{listBeneficiaries};
        }
    }
}
