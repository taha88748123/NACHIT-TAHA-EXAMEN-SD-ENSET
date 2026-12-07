package ma.enset.banking.chatbot.agent;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.ai.tool.definition.ToolDefinition;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class BankingAssistantAgentTest {

    private final List<String> invoked = new ArrayList<>();

    private ToolCallback callback(String name, String response) {
        return new ToolCallback() {
            @Override
            public ToolDefinition getToolDefinition() {
                return ToolDefinition.builder()
                        .name(name)
                        .description("outil de test")
                        .inputSchema("{\"type\":\"object\"}")
                        .build();
            }

            @Override
            public String call(String toolInput) {
                invoked.add(name);
                return response;
            }
        };
    }

    private BankingAssistantAgent agent() {
        ToolCallback[] callbacks = {
                callback("beneficiary_list_beneficiaries", """
                        [{"id":"b1","nom":"NACHIT","prenom":"Taha","rib":"011780000012345678901296","typePersonne":"PHYSIQUE"}]
                        """),
                callback("beneficiary_count_beneficiaries", "3"),
                callback("beneficiary_find_beneficiary_by_rib", """
                        {"id":"b1","nom":"NACHIT","prenom":"Taha","rib":"011780000012345678901296","typePersonne":"PHYSIQUE"}
                        """),
                callback("transfer_list_transfers", """
                        [{"id":"t1","beneficiaryId":"b1","sourceRib":"011780000012345678901296","montant":250.00,
                          "description":"Loyer","date":"2026-12-07","type":"NORMAL","status":"PENDING"}]
                        """),
                callback("transfer_transfer_statistics", """
                        {"PENDING":2,"EXECUTED":5,"REJECTED":1,"CANCELED":0,"TOTAL":8}
                        """),
                callback("transfer_get_transfer", """
                        {"id":"t1","beneficiaryId":"b1","sourceRib":"011780000012345678901296","montant":250.00,
                         "date":"2026-12-07","type":"NORMAL","status":"PENDING"}
                        """)
        };
        ToolCallbackProvider provider = () -> callbacks;
        return new BankingAssistantAgent(provider, new ObjectMapper());
    }

    @Test
    void should_greet_without_calling_tools() {
        BankingAssistantAgent.AssistantAnswer answer = agent().answer("Bonjour");

        assertThat(answer.text()).contains("assistant bancaire");
        assertThat(answer.toolsUsed()).isEmpty();
    }

    @Test
    void should_list_beneficiaries_through_mcp() {
        BankingAssistantAgent.AssistantAnswer answer = agent().answer("Liste mes beneficiaires");

        assertThat(invoked).containsExactly("beneficiary_list_beneficiaries");
        assertThat(answer.text()).contains("NACHIT").contains("RIB");
    }

    @Test
    void should_filter_pending_transfers() {
        BankingAssistantAgent.AssistantAnswer answer = agent().answer("Liste les virements en attente");

        assertThat(invoked).containsExactly("transfer_list_transfers");
        assertThat(answer.text()).contains("PENDING").contains("250");
    }

    @Test
    void should_compute_transfer_statistics() {
        BankingAssistantAgent.AssistantAnswer answer = agent().answer("Donne les statistiques des virements");

        assertThat(invoked).containsExactly("transfer_transfer_statistics");
        assertThat(answer.text()).contains("Total : 8");
    }

    @Test
    void should_find_beneficiary_by_rib() {
        BankingAssistantAgent.AssistantAnswer answer = agent()
                .answer("Quel beneficiaire possede le RIB 011780000012345678901296 ?");
        assertThat(invoked).containsExactly("beneficiary_find_beneficiary_by_rib");
        assertThat(answer.text()).contains("NACHIT");
    }

    @Test
    void should_get_transfer_by_uuid() {
        BankingAssistantAgent.AssistantAnswer answer = agent()
                .answer("Donne-moi le virement 11111111-2222-3333-4444-555555555555");

        assertThat(invoked).containsExactly("transfer_get_transfer");
        assertThat(answer.text()).contains("250").contains("PENDING");
    }

    @Test
    void should_handle_unavailable_tool_gracefully() {
        ToolCallbackProvider emptyProvider = () -> new ToolCallback[0];
        BankingAssistantAgent agent = new BankingAssistantAgent(emptyProvider, new ObjectMapper());

        BankingAssistantAgent.AssistantAnswer answer = agent.answer("Liste les virements");

        assertThat(answer.text()).contains("indisponible");
    }

    @Test
    void should_unwrap_the_mcp_content_envelope() {
        ToolCallback callback = callback("list_beneficiaries", """
                [{"type":"text","text":"[{\\"id\\":\\"b9\\",\\"nom\\":\\"IDRISSI\\",\\"prenom\\":\\"Yasmine\\",\\"rib\\":\\"011780000012345678901296\\",\\"typePersonne\\":\\"PHYSIQUE\\"}]"}]
                """);
        ToolCallbackProvider provider = () -> new ToolCallback[]{callback};

        BankingAssistantAgent.AssistantAnswer answer =
                new BankingAssistantAgent(provider, new ObjectMapper()).answer("Liste mes beneficiaires");

        assertThat(answer.text()).contains("IDRISSI").contains("Yasmine");
    }
}

