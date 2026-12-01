package com.gmoreno.financialapi;

import com.gmoreno.financialapi.dto.FinancialSummaryResponse;
import com.gmoreno.financialapi.dto.TransactionResponse;
import com.gmoreno.financialapi.exception.InvalidDateRangeException;
import com.gmoreno.financialapi.model.Transaction;
import com.gmoreno.financialapi.model.TransactionType;
import com.gmoreno.financialapi.repository.TransactionRepository;
import com.gmoreno.financialapi.service.TransactionService;
import org.springframework.beans.factory.annotation.Autowired;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.testcontainers.junit.jupiter.Testcontainers;

import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;

import java.util.Optional;
import java.util.List;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
class FinancialApiApplicationTests {

    @Autowired
    private TransactionRepository transactionRepository;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private TransactionService transactionService;

    @Container
    static PostgreSQLContainer<?> postgres =
            new PostgreSQLContainer<>("postgres:17");

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
    }

    @Test
    void contextLoads() {
    }

    @Test
    void shouldExposeOpenApiDocumentationThroughHttp() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.openapi").exists())
                .andExpect(jsonPath(
                        "$.paths['/api/transactions'].get.responses['200']"
                ).exists())
                .andExpect(jsonPath(
                        "$.paths['/api/transactions/{id}'].get.responses['404']"
                ).exists())
                .andExpect(jsonPath(
                        "$.paths['/api/transactions'].post.responses['201']"
                ).exists())
                .andExpect(jsonPath(
                        "$.paths['/api/transactions'].post.responses['400']"
                ).exists())
                .andExpect(jsonPath(
                        "$.paths['/api/transactions/{id}'].put.responses['200']"
                ).exists())
                .andExpect(jsonPath(
                        "$.paths['/api/transactions/{id}'].put.responses['404']"
                ).exists())
                .andExpect(jsonPath(
                        "$.paths['/api/transactions/{id}'].delete.responses['204']"
                ).exists())
                .andExpect(jsonPath(
                        "$.paths['/api/transactions/{id}'].delete.responses['404']"
                ).exists())
                .andExpect(jsonPath(
                        "$.paths['/api/transactions/summary'].get.responses['200']"
                ).exists())
                .andExpect(jsonPath(
                        "$.paths['/api/transactions/summary'].get.responses['400']"
                ).exists())
                .andExpect(jsonPath(
                        "$.paths['/api/transactions'].post.responses['400'].content.*.examples.ErroDeValidacao"
                ).exists())
                .andExpect(jsonPath(
                        "$.paths['/api/transactions/{id}'].get.responses['404'].content.*.examples.TransacaoNaoEncontrada"
                ).exists())
                .andExpect(jsonPath(
                        "$.paths['/api/transactions/{id}'].put.responses['400'].content.*.examples.ErroDeValidacao"
                ).exists())
                .andExpect(jsonPath(
                        "$.paths['/api/transactions/{id}'].put.responses['404'].content.*.examples.TransacaoNaoEncontrada"
                ).exists())
                .andExpect(jsonPath(
                        "$.paths['/api/transactions/{id}'].delete.responses['404'].content.*.examples.TransacaoNaoEncontrada"
                ).exists())
                .andExpect(jsonPath(
                        "$.paths['/api/transactions/summary'].get.responses['400'].content.*.examples.PeriodoIncompleto"
                ).exists());
    }

    @Test
    void shouldCreateTransaction() {
        LocalDate date = LocalDate.of(2026, 9, 17);
        BigDecimal amount = new BigDecimal("150.50");

        Transaction transaction = new Transaction(
                "Supermercado",
                amount,
                TransactionType.DESPESA,
                date
        );

        assertEquals("Supermercado", transaction.getDescription());
        assertEquals(amount, transaction.getAmount());
        assertEquals(TransactionType.DESPESA, transaction.getType());
        assertEquals(date, transaction.getDate());
    }

    @Test
    void shouldSaveTransaction() {
        LocalDate date = LocalDate.of(2026, 9, 21);
        BigDecimal amount = new BigDecimal("200.00");

        Transaction transaction = new Transaction(
                "Teste Repository",
                amount,
                TransactionType.DESPESA,
                date
        );

       Transaction savedTransaction = transactionRepository.save(transaction);

       assertNotNull(savedTransaction.getId());

    }

    @Test
    void shouldFindTransactionById() {
       LocalDate date = LocalDate.of(2026, 9, 21);
       BigDecimal amount = new BigDecimal("300.00");

       Transaction transaction = new Transaction(
              "Teste FindById",
              amount,
              TransactionType.RECEITA,
              date
       );

       Transaction savedTransaction = transactionRepository.save(transaction);

       Optional<Transaction> foundTransaction =
               transactionRepository.findById(savedTransaction.getId());

       assertTrue(foundTransaction.isPresent());

       Transaction retrievedTransaction = foundTransaction.get();

      assertEquals("Teste FindById", retrievedTransaction.getDescription());
      assertEquals(amount, retrievedTransaction.getAmount());
      assertEquals(TransactionType.RECEITA, retrievedTransaction.getType());
      assertEquals(date, retrievedTransaction.getDate());

   }

    @Test
    void shouldFindAllTransactions() {
        transactionRepository.save(
                new Transaction(
                        "Teste FindAll",
                        new BigDecimal("100.00"),
                        TransactionType.RECEITA,
                        LocalDate.now()
                )
        );

        List<Transaction> transactions = transactionRepository.findAll();

        assertFalse(transactions.isEmpty());
    }

    @Test
    void shouldGetTransactionByIdThroughHttp() throws Exception {
        Transaction savedTransaction = transactionRepository.save(
                new Transaction(
                        "Teste HTTP GET",
                        new BigDecimal("150.00"),
                        TransactionType.RECEITA,
                        LocalDate.now()
                )
        );

        mockMvc.perform(get("/api/transactions/{id}", savedTransaction.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(savedTransaction.getId()))
                .andExpect(jsonPath("$.description").value("Teste HTTP GET"))
                .andExpect(jsonPath("$.amount").value(150.00))
                .andExpect(jsonPath("$.type").value("RECEITA"));;
    }

    @Test
    void shouldReturnNotFoundWhenTransactionDoesNotExist() throws Exception {
        mockMvc.perform(get("/api/transactions/{id}", 999999L))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.path").value("/api/transactions/999999"));
    }
    @Test
    void shouldReturnStandardErrorWhenTransactionIdIsInvalid() throws Exception {
        mockMvc.perform(get("/api/transactions/abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("Parâmetro inválido"))
                .andExpect(jsonPath("$.errors.id")
                        .value("possui valor inválido"))
                .andExpect(jsonPath("$.path").value("/api/transactions/abc"));
    }
    @Test
    void shouldCreateTransactionThroughHttp() throws Exception {
        String json = """
        {
            "description": "Teste HTTP POST",
            "amount": 250.00,
            "type": "DESPESA",
            "date": "2026-09-22"
        }
        """;

        mockMvc.perform(post("/api/transactions")
                        .contentType("application/json")
                        .content(json))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.description").value("Teste HTTP POST"))
                .andExpect(jsonPath("$.amount").value(250.00))
                .andExpect(jsonPath("$.type").value("DESPESA"))
                .andExpect(jsonPath("$.date").value("2026-09-22"));
    }

    @Test
    void shouldGetAllTransactionsThroughHttp() throws Exception {

        transactionRepository.deleteAll();

        transactionRepository.save(
                new Transaction(
                        "Teste HTTP LIST",
                        new BigDecimal("300.00"),
                        TransactionType.RECEITA,
                        LocalDate.now()
                )
        );

        mockMvc.perform(get("/api/transactions"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.content[?(@.description == 'Teste HTTP LIST')]").exists())
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(10))
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.totalPages").value(1));
    }
    @Test
    void shouldGetTransactionsWithPaginationParameters() throws Exception {

        mockMvc.perform(get("/api/transactions?page=0&size=5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(5));

    }

    @Test
    void shouldGetSecondPageOfTransactions() throws Exception {
        mockMvc.perform(get("/api/transactions?page=1&size=5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page").value(1))
                .andExpect(jsonPath("$.size").value(5));
    }

    @Test
    void shouldSeparateTransactionsIntoPages() throws Exception {

        transactionRepository.deleteAll();

        for (int i = 1; i <= 6; i++) {
            transactionRepository.save(
                    new Transaction(
                            "Transação paginação " + i,
                            new BigDecimal("10.00"),
                            TransactionType.RECEITA,
                            LocalDate.now()
                    )
            );

        }
        MvcResult firstPage = mockMvc.perform(
                        get("/api/transactions?page=0&size=3&sort=id,asc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(3))
                .andExpect(jsonPath("$.size").value(3))
                .andExpect(jsonPath("$.totalPages").value(2))
                .andReturn();

        MvcResult secondPage = mockMvc.perform(
                        get("/api/transactions?page=1&size=3&sort=id,asc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(3))
                .andExpect(jsonPath("$.size").value(3))
                .andExpect(jsonPath("$.totalPages").value(2))
                .andReturn();

        String firstPageBody = firstPage.getResponse().getContentAsString();
        String secondPageBody = secondPage.getResponse().getContentAsString();

        assertTrue(firstPageBody.contains("Transação paginação 1"));
        assertTrue(firstPageBody.contains("Transação paginação 2"));
        assertTrue(firstPageBody.contains("Transação paginação 3"));

        assertTrue(secondPageBody.contains("Transação paginação 4"));
        assertTrue(secondPageBody.contains("Transação paginação 5"));
        assertTrue(secondPageBody.contains("Transação paginação 6"));

    }

    @Test
    void shouldRejectTransactionWithoutDescription() throws Exception {
        String json = """
        {
            "description": "",
            "amount": 100.00,
            "type": "DESPESA",
            "date": "2026-09-23"
        }
        """;

        mockMvc.perform(post("/api/transactions")
                        .contentType("application/json")
                        .content(json))
                .andExpect(status().isBadRequest());
    }

    @Test
    void shouldRejectTransactionWithWhitespaceOnlyDescription() throws Exception {
        String json = """
            {
                "description": "   ",
                "amount": 100.00,
                "type": "DESPESA",
                "date": "2026-10-25"
            }
            """;

        mockMvc.perform(post("/api/transactions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.description")
                        .value("não pode estar em branco"));
    }

    @Test
    void shouldRejectTransactionWithNegativeAmount() throws Exception {
        String json = """
        {
            "description": "Teste valor negativo",
            "amount": -100.00,
            "type": "DESPESA",
            "date": "2026-09-23"
        }
        """;

        mockMvc.perform(post("/api/transactions")
                        .contentType("application/json")
                        .content(json))
                .andExpect(status().isBadRequest());
    }

    @Test
    void shouldRejectTransactionWithZeroAmount() throws Exception {
        String json = """
            {
                "description": "Teste valor zero",
                "amount": 0.00,
                "type": "DESPESA",
                "date": "2026-10-25"
            }
            """;

        mockMvc.perform(post("/api/transactions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.amount")
                        .value("deve ser maior que 0"));
    }

    @Test
    void shouldRejectTransactionWithoutType() throws Exception {
        String json = """
        {
            "description": "Teste sem tipo",
            "amount": 100.00,
            "type": "",
            "date": "2026-09-23"
        }
        """;

        mockMvc.perform(post("/api/transactions")
                        .contentType("application/json")
                        .content(json))
                .andExpect(status().isBadRequest());
    }

    @Test
    void shouldRejectTransactionWithoutDate() throws Exception {
        String json = """
        {
            "description": "Teste sem data",
            "amount": 100.00,
            "type": "DESPESA",
            "date": null
        }
        """;

        mockMvc.perform(post("/api/transactions")
                        .contentType("application/json")
                        .content(json))
                .andExpect(status().isBadRequest());
    }

    @Test
    void shouldUpdateTransactionThroughHttp() throws Exception {
        Transaction transaction = new Transaction(
                "Conta antiga",
                new BigDecimal("100.00"),
                TransactionType.DESPESA,
                LocalDate.of(2026, 9, 20)
        );

        Transaction savedTransaction = transactionRepository.save(transaction);

        String json = """
            {
                "description": "Conta atualizada",
                "amount": 150.00,
                "type": "DESPESA",
                "date": "2026-09-25"
            }
            """;

        mockMvc.perform(put("/api/transactions/" + savedTransaction.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.description").value("Conta atualizada"))
                .andExpect(jsonPath("$.amount").value(150.00))
                .andExpect(jsonPath("$.type").value("DESPESA"))
                .andExpect(jsonPath("$.date").value("2026-09-25"));
    }

    @Test
    void shouldNotUpdateTransactionWhenRequestIsInvalid() throws Exception {
        Transaction original = transactionRepository.save(
                new Transaction(
                        "Conta original",
                        new BigDecimal("100.00"),
                        TransactionType.DESPESA,
                        LocalDate.of(2026, 9, 20)
                )
        );

        String requestBody = """
            {
                "description": "Tentativa de atualização",
                "amount": -150.00,
                "type": "DESPESA",
                "date": "2026-09-25"
            }
            """;

        mockMvc.perform(
                        put("/api/transactions/" + original.getId())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(requestBody)
                )
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.amount")
                        .value("deve ser maior que 0"));

        Transaction unchanged = transactionRepository
                .findById(original.getId())
                .orElseThrow();

        assertEquals("Conta original", unchanged.getDescription());
        assertEquals(new BigDecimal("100.00"), unchanged.getAmount());
        assertEquals(
                LocalDate.of(2026, 9, 20),
                unchanged.getDate()
        );
    }

    @Test
    void shouldReturnNotFoundWhenUpdatingTransactionDoesNotExist() throws Exception {
        String json = """
            {
                "description": "Conta atualizada",
                "amount": 150.00,
                "type": "DESPESA",
                "date": "2026-09-25"
            }
            """;

        mockMvc.perform(put("/api/transactions/999999")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isNotFound());
    }

    @Test
    void shouldDeleteTransactionThroughHttp() throws Exception {
        Transaction transaction = new Transaction(
                "Conta para excluir",
                new BigDecimal("100.00"),
                TransactionType.DESPESA,
                LocalDate.of(2026, 9, 20)
        );

        Transaction savedTransaction = transactionRepository.save(transaction);

        mockMvc.perform(delete("/api/transactions/" + savedTransaction.getId()))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/transactions/" + savedTransaction.getId()))
                .andExpect(status().isNotFound());
    }

    @Test
    void shouldReturnNotFoundWhenDeletingTransactionDoesNotExist() throws Exception {
        mockMvc.perform(delete("/api/transactions/999999"))
                .andExpect(status().isNotFound());
    }

    @Test
    void shouldReturnValidationErrorsWhenCreatingInvalidTransaction() throws Exception {

        long transactionsBefore = transactionRepository.count();

        String requestBody = """
            {
                "description": "",
                "amount": -100,
                "type": null,
                "date": null
            }
            """;

        mockMvc.perform(post("/api/transactions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.description").value("não pode estar em branco"))
                .andExpect(jsonPath("$.errors.amount").value("deve ser maior que 0"))
                .andExpect(jsonPath("$.errors.type").value("não pode ser nulo"))
                .andExpect(jsonPath("$.errors.date").value("não pode ser nulo"));

        assertEquals(
                transactionsBefore,
                transactionRepository.count(),
                "Uma transação inválida não deve ser persistida"
        );

    }
    @Test
    void shouldRejectTransactionWithMoreThanTwoDecimalPlaces() throws Exception {

        String requestBody = """
        {
            "description": "Teste decimal",
            "amount": 100.999,
            "type": "DESPESA",
            "date": "2026-09-24"
        }
        """;

        mockMvc.perform(post("/api/transactions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.amount")
                        .value("deve ter no máximo 14 dígitos inteiros e 2 casas decimais"));
    }
    @Test
    void shouldSumTransactionsByType() {

        transactionRepository.deleteAll();

        transactionRepository.save(
                new Transaction(
                        "Receita teste 1",
                        new BigDecimal("100.00"),
                        TransactionType.RECEITA,
                        LocalDate.of(2026, 9, 24)
                )
        );

        transactionRepository.save(
                new Transaction(
                        "Receita teste 2",
                        new BigDecimal("250.50"),
                        TransactionType.RECEITA,
                        LocalDate.of(2026, 9, 24)
                )
        );

        transactionRepository.save(
                new Transaction(
                        "Despesa teste",
                        new BigDecimal("80.00"),
                        TransactionType.DESPESA,
                        LocalDate.of(2026, 9, 24)
                )
        );

        BigDecimal totalReceitas =
                transactionRepository.sumAmountByType(TransactionType.RECEITA);

        assertEquals(new BigDecimal("350.50"), totalReceitas);

        BigDecimal totalDespesas =
                transactionRepository.sumAmountByType(TransactionType.DESPESA);

        assertEquals(new BigDecimal("80.00"), totalDespesas);
    }
    @Test
    void shouldCalculateFinancialSummary() {

        transactionRepository.deleteAll();

        transactionRepository.save(
                new Transaction(
                        "Receita teste",
                        new BigDecimal("1000.00"),
                        TransactionType.RECEITA,
                        LocalDate.of(2026, 9, 24)
                )
        );

        transactionRepository.save(
                new Transaction(
                        "Despesa teste",
                        new BigDecimal("350.00"),
                        TransactionType.DESPESA,
                        LocalDate.of(2026, 9, 24)
                )
        );

        FinancialSummaryResponse summary =
                transactionService.getFinancialSummary();

        assertEquals(new BigDecimal("1000.00"), summary.getTotalReceitas());
        assertEquals(new BigDecimal("350.00"), summary.getTotalDespesas());
        assertEquals(new BigDecimal("650.00"), summary.getSaldo());
    }
    @Test
    void shouldCalculateFinancialSummaryByPeriod() {

        transactionRepository.deleteAll();

        transactionRepository.save(
                new Transaction(
                        "Receita agosto",
                        new BigDecimal("500.00"),
                        TransactionType.RECEITA,
                        LocalDate.of(2026, 8, 31)
                )
        );

        transactionRepository.save(
                new Transaction(
                        "Receita setembro",
                        new BigDecimal("1000.00"),
                        TransactionType.RECEITA,
                        LocalDate.of(2026, 9, 15)
                )
        );

        transactionRepository.save(
                new Transaction(
                        "Despesa setembro",
                        new BigDecimal("350.00"),
                        TransactionType.DESPESA,
                        LocalDate.of(2026, 9, 20)
                )
        );

        transactionRepository.save(
                new Transaction(
                        "Despesa outubro",
                        new BigDecimal("200.00"),
                        TransactionType.DESPESA,
                        LocalDate.of(2026, 10, 1)
                )
        );

        FinancialSummaryResponse summary =
                transactionService.getFinancialSummary(
                        LocalDate.of(2026, 9, 1),
                        LocalDate.of(2026, 9, 30)
                );

        assertEquals(new BigDecimal("1000.00"), summary.getTotalReceitas());
        assertEquals(new BigDecimal("350.00"), summary.getTotalDespesas());
        assertEquals(new BigDecimal("650.00"), summary.getSaldo());
    }

    @Test
    void shouldRejectFinancialSummaryWhenStartDateIsAfterEndDateInService() {

        assertThrows(
                InvalidDateRangeException.class,
                () -> transactionService.getFinancialSummary(
                        LocalDate.of(2026, 9, 30),
                        LocalDate.of(2026, 9, 1)
                )
        );
    }

    @Test
    void shouldGetFinancialSummaryThroughHttp() throws Exception {

        transactionRepository.deleteAll();

        transactionRepository.save(
                new Transaction(
                        "Receita teste",
                        new BigDecimal("1000.00"),
                        TransactionType.RECEITA,
                        LocalDate.of(2026, 9, 24)
                )
        );

        transactionRepository.save(
                new Transaction(
                        "Despesa teste",
                        new BigDecimal("350.00"),
                        TransactionType.DESPESA,
                        LocalDate.of(2026, 9, 24)
                )
        );

        mockMvc.perform(get("/api/transactions/summary"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalReceitas").value(1000.00))
                .andExpect(jsonPath("$.totalDespesas").value(350.00))
                .andExpect(jsonPath("$.saldo").value(650.00));
    }
    @Test
    void shouldGetFinancialSummaryByPeriodThroughHttp() throws Exception {

        transactionRepository.deleteAll();

        transactionRepository.save(
                new Transaction(
                        "Receita agosto",
                        new BigDecimal("500.00"),
                        TransactionType.RECEITA,
                        LocalDate.of(2026, 8, 31)
                )
        );

        transactionRepository.save(
                new Transaction(
                        "Receita setembro",
                        new BigDecimal("1000.00"),
                        TransactionType.RECEITA,
                        LocalDate.of(2026, 9, 15)
                )
        );

        transactionRepository.save(
                new Transaction(
                        "Despesa setembro",
                        new BigDecimal("350.00"),
                        TransactionType.DESPESA,
                        LocalDate.of(2026, 9, 20)
                )
        );

        transactionRepository.save(
                new Transaction(
                        "Despesa outubro",
                        new BigDecimal("200.00"),
                        TransactionType.DESPESA,
                        LocalDate.of(2026, 10, 1)
                )
        );

        mockMvc.perform(
                        get("/api/transactions/summary")
                                .param("startDate", "2026-09-01")
                                .param("endDate", "2026-09-30")
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalReceitas").value(1000.00))
                .andExpect(jsonPath("$.totalDespesas").value(350.00))
                .andExpect(jsonPath("$.saldo").value(650.00));
    }
    @Test
    void shouldRejectFinancialSummaryWithIncompletePeriod() throws Exception {

        mockMvc.perform(
                        get("/api/transactions/summary")
                                .param("startDate", "2026-09-01")
                )
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message")
                        .value("Período incompleto"))
                .andExpect(jsonPath("$.errors.period")
                        .value("startDate e endDate devem ser informados juntos"))
                .andExpect(jsonPath("$.path")
                        .value("/api/transactions/summary"));

        mockMvc.perform(
                        get("/api/transactions/summary")
                                .param("endDate", "2026-09-30")
                )
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message")
                        .value("Período incompleto"))
                .andExpect(jsonPath("$.errors.period")
                        .value("startDate e endDate devem ser informados juntos"))
                .andExpect(jsonPath("$.path")
                        .value("/api/transactions/summary"));
    }

    @Test
    void shouldRejectFinancialSummaryWhenStartDateIsAfterEndDate() throws Exception {

        mockMvc.perform(
                        get("/api/transactions/summary")
                                .param("startDate", "2026-09-30")
                                .param("endDate", "2026-09-01")
                )
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message")
                        .value("A data inicial não pode ser posterior à data final"))
                .andExpect(jsonPath("$.errors.startDate")
                        .value("não pode ser posterior à data final"))
                .andExpect(jsonPath("$.path")
                        .value("/api/transactions/summary"));
    }

    @Test
    void shouldRejectFinancialSummaryWithInvalidDateFormat() throws Exception {

        mockMvc.perform(
                        get("/api/transactions/summary")
                                .param("startDate", "24/09/2026")
                                .param("endDate", "2026-09-30")
                )
                .andExpect(status().isBadRequest());
    }
    @Test
    void shouldReturnStandardErrorWhenFinancialSummaryHasInvalidDateFormat() throws Exception {

        mockMvc.perform(
                        get("/api/transactions/summary")
                                .param("startDate", "24/09/2026")
                                .param("endDate", "2026-09-30")
                )
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("Parâmetro inválido"))
                .andExpect(jsonPath("$.errors.startDate")
                        .value("deve estar no formato yyyy-MM-dd"))
                .andExpect(jsonPath("$.path")
                        .value("/api/transactions/summary"));
    }
    @Test
    void shouldMapTransactionToTransactionResponse() {

        Transaction transaction = new Transaction(
                "Salário",
                new BigDecimal("5000.00"),
                TransactionType.RECEITA,
                LocalDate.of(2026, 10, 2)
        );

        transaction.setId(100L);

        TransactionResponse response =
                TransactionResponse.from(transaction);

        assertEquals(100L, response.getId());
        assertEquals("Salário", response.getDescription());
        assertEquals(new BigDecimal("5000.00"), response.getAmount());
        assertEquals(TransactionType.RECEITA, response.getType());
        assertEquals(LocalDate.of(2026, 10, 2), response.getDate());
    }


    @Test
    void shouldRejectTransactionWithoutAmount() throws Exception {
        String json = """
    {
        "description": "Teste sem valor",
        "type": "DESPESA",
        "date": "2026-09-22"
    }
    """;

        mockMvc.perform(post("/api/transactions")
                        .contentType("application/json")
                        .content(json))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.path").value("/api/transactions"));
    }

    @Test
    void shouldSortTransactionsByIdAscendingByDefault() throws Exception {

        transactionRepository.deleteAll();

        Transaction first = transactionRepository.save(
                new Transaction(
                        "Ordenação A",
                        new BigDecimal("10.00"),
                        TransactionType.RECEITA,
                        LocalDate.now()
                )
        );

        Transaction second = transactionRepository.save(
                new Transaction(
                        "Ordenação B",
                        new BigDecimal("20.00"),
                        TransactionType.RECEITA,
                        LocalDate.now()
                )
        );

        Transaction third = transactionRepository.save(
                new Transaction(
                        "Ordenação C",
                        new BigDecimal("30.00"),
                        TransactionType.RECEITA,
                        LocalDate.now()
                )
        );

        mockMvc.perform(get("/api/transactions"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(3))
                .andExpect(jsonPath("$.content[0].id").value(first.getId()))
                .andExpect(jsonPath("$.content[1].id").value(second.getId()))
                .andExpect(jsonPath("$.content[2].id").value(third.getId()));

        mockMvc.perform(get("/api/transactions?sort=description,desc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(3))
                .andExpect(jsonPath("$.content[0].id").value(third.getId()))
                .andExpect(jsonPath("$.content[1].id").value(second.getId()))
                .andExpect(jsonPath("$.content[2].id").value(first.getId()));

    }

    @Test
    void shouldFilterTransactionsByType() throws Exception {

        transactionRepository.deleteAll();

        transactionRepository.save(
                new Transaction(
                        "Receita para filtro",
                        new BigDecimal("100.00"),
                        TransactionType.RECEITA,
                        LocalDate.now()
                )
        );

        transactionRepository.save(
                new Transaction(
                        "Despesa para filtro",
                        new BigDecimal("50.00"),
                        TransactionType.DESPESA,
                        LocalDate.now()
                )
        );

        mockMvc.perform(get("/api/transactions?type=RECEITA"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].description")
                        .value("Receita para filtro"))
                .andExpect(jsonPath("$.totalElements").value(1));

        mockMvc.perform(get("/api/transactions?type=DESPESA"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].description")
                        .value("Despesa para filtro"))
                .andExpect(jsonPath("$.totalElements").value(1));

        mockMvc.perform(get("/api/transactions"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(2))
                .andExpect(jsonPath("$.totalElements").value(2));

    }

    @Test
    void shouldPaginateFilteredTransactions() throws Exception {

        transactionRepository.deleteAll();

        for (int i = 1; i <= 3; i++) {
            transactionRepository.save(
                    new Transaction(
                            "Receita paginação " + i,
                            new BigDecimal("10.00"),
                            TransactionType.RECEITA,
                            LocalDate.now()
                    )
            );
        }

        transactionRepository.save(
                new Transaction(
                        "Despesa paginação",
                        new BigDecimal("50.00"),
                        TransactionType.DESPESA,
                        LocalDate.now()
                )
        );

        mockMvc.perform(get("/api/transactions?type=RECEITA&page=0&size=2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(2))
                .andExpect(jsonPath("$.size").value(2))
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.totalElements").value(3))
                .andExpect(jsonPath("$.totalPages").value(2));

        mockMvc.perform(get("/api/transactions?type=RECEITA&page=1&size=2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].description")
                        .value("Receita paginação 3"))
                .andExpect(jsonPath("$.page").value(1))
                .andExpect(jsonPath("$.size").value(2))
                .andExpect(jsonPath("$.totalElements").value(3))
                .andExpect(jsonPath("$.totalPages").value(2));


    }

    @Test
    void shouldFilterTransactionsByDateRange() throws Exception {

        transactionRepository.deleteAll();

        transactionRepository.save(
                new Transaction(
                        "Transação anterior",
                        new BigDecimal("40.00"),
                        TransactionType.DESPESA,
                        LocalDate.of(2026, 9, 30)
                )
        );

        transactionRepository.save(
                new Transaction(
                        "Transação dentro do período",
                        new BigDecimal("100.00"),
                        TransactionType.RECEITA,
                        LocalDate.of(2026, 10, 15)
                )
        );

        transactionRepository.save(
                new Transaction(
                        "Transação posterior",
                        new BigDecimal("60.00"),
                        TransactionType.DESPESA,
                        LocalDate.of(2026, 11, 1)
                )
        );

        mockMvc.perform(get("/api/transactions"
                        + "?startDate=2026-10-01"
                        + "&endDate=2026-10-31"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].description")
                        .value("Transação dentro do período"))
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.totalPages").value(1));


    }

    @Test
    void shouldFilterTransactionsByTypeAndDateRange() throws Exception {

        transactionRepository.deleteAll();

        transactionRepository.save(
                new Transaction(
                        "Receita em outubro",
                        new BigDecimal("200.00"),
                        TransactionType.RECEITA,
                        LocalDate.of(2026, 10, 10)
                )
        );

        transactionRepository.save(
                new Transaction(
                        "Despesa em outubro",
                        new BigDecimal("80.00"),
                        TransactionType.DESPESA,
                        LocalDate.of(2026, 10, 15)
                )
        );

        transactionRepository.save(
                new Transaction(
                        "Despesa em setembro",
                        new BigDecimal("40.00"),
                        TransactionType.DESPESA,
                        LocalDate.of(2026, 9, 30)
                )
        );

        mockMvc.perform(get("/api/transactions"
                        + "?type=DESPESA"
                        + "&startDate=2026-10-01"
                        + "&endDate=2026-10-31"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].description")
                        .value("Despesa em outubro"))
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.totalPages").value(1));

    }

    @Test
    void shouldRejectIncompleteTransactionDateRange() throws Exception {

        mockMvc.perform(get("/api/transactions?startDate=2026-10-01"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(get("/api/transactions?endDate=2026-10-31"))
                .andExpect(status().isBadRequest());

    }

    @Test
    void shouldRejectTransactionDateRangeWithStartAfterEnd() throws Exception {

        mockMvc.perform(get("/api/transactions"
                        + "?startDate=2026-10-31"
                        + "&endDate=2026-10-01"))
                .andExpect(status().isBadRequest());

    }

    @Test
    void shouldRejectInvalidTransactionType() throws Exception {

        mockMvc.perform(get("/api/transactions?type=INVESTIMENTO"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.type")
                        .value("deve ser RECEITA ou DESPESA"));

    }

    @Test
    void shouldRejectInvalidTransactionDateFormat() throws Exception {

        mockMvc.perform(get("/api/transactions?startDate=22-10-2026"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.startDate")
                        .value("deve estar no formato yyyy-MM-dd"));

    }

    @Test
    void shouldReturnStandardErrorWhenEndDateHasInvalidFormat() throws Exception {
        mockMvc.perform(get("/api/transactions")
                        .param("endDate", "22-10-2026"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("Parâmetro inválido"))
                .andExpect(jsonPath("$.errors.endDate")
                        .value("deve estar no formato yyyy-MM-dd"))
                .andExpect(jsonPath("$.path").value("/api/transactions"));
    }

    @Test
    void shouldHandleNegativePageParameter() throws Exception {

        mockMvc.perform(get("/api/transactions?page=-1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page").value(0));

    }

    @Test
    void shouldHandleZeroPageSizeParameter() throws Exception {

        mockMvc.perform(get("/api/transactions?size=0"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.size").value(10));

    }

    @Test
    void shouldReturnEmptyContentForPageBeyondAvailableRecords() throws Exception {

        transactionRepository.deleteAll();

        transactionRepository.save(
                new Transaction(
                        "Transação teste página 1",
                        new BigDecimal("20.00"),
                        TransactionType.RECEITA,
                        LocalDate.now()
                )
        );

        transactionRepository.save(
                new Transaction(
                        "Transação teste página 2",
                        new BigDecimal("30.00"),
                        TransactionType.DESPESA,
                        LocalDate.now()
                )
        );

        mockMvc.perform(get("/api/transactions?page=99"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.content").isEmpty())
                .andExpect(jsonPath("$.page").value(99))
                .andExpect(jsonPath("$.totalElements").value(2));

    }

    @Test
    void shouldFilterTransactionsByAmountRange() throws Exception {

        transactionRepository.deleteAll();

        transactionRepository.save(
                new Transaction(
                        "Transação valor baixo",
                        new BigDecimal("25.00"),
                        TransactionType.DESPESA,
                        LocalDate.now()
                )
        );

        transactionRepository.save(
                new Transaction(
                        "Transação valor médio",
                        new BigDecimal("100.00"),
                        TransactionType.DESPESA,
                        LocalDate.now()
                )
        );

        transactionRepository.save(
                new Transaction(
                        "Transação valor alto",
                        new BigDecimal("250.00"),
                        TransactionType.DESPESA,
                        LocalDate.now()
                )
        );

        mockMvc.perform(get("/api/transactions?minAmount=50&maxAmount=200"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].description")
                        .value("Transação valor médio"))
                .andExpect(jsonPath("$.totalElements").value(1));

        mockMvc.perform(get("/api/transactions?minAmount=100"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(2))
                .andExpect(jsonPath("$.totalElements").value(2));

        mockMvc.perform(get("/api/transactions?maxAmount=100"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(2))
                .andExpect(jsonPath("$.totalElements").value(2));

    }

    @Test
    void shouldRejectAmountRangeWithMinGreaterThanMax() throws Exception {

        mockMvc.perform(get("/api/transactions?minAmount=200&maxAmount=50"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message")
                        .value("O valor mínimo não pode ser maior que o valor máximo"))
                .andExpect(jsonPath("$.errors.minAmount")
                        .value("O valor mínimo não pode ser maior que o valor máximo"))
                .andExpect(jsonPath("$.path").value("/api/transactions"));

    }

    @Test
    void shouldRejectNegativeAmountFilter() throws Exception {

        mockMvc.perform(get("/api/transactions?minAmount=-10"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.minAmount")
                        .value("O valor mínimo não pode ser negativo"))
                .andExpect(jsonPath("$.path").value("/api/transactions"));

        mockMvc.perform(get("/api/transactions?maxAmount=-10"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.maxAmount")
                        .value("O valor máximo não pode ser negativo"))
                .andExpect(jsonPath("$.path").value("/api/transactions"));

    }

    @Test
    void shouldApplyAllTransactionFiltersTogether() throws Exception {

        transactionRepository.deleteAll();

        transactionRepository.save(
                new Transaction(
                        "Receita em outubro",
                        new BigDecimal("100.00"),
                        TransactionType.RECEITA,
                        LocalDate.of(2026, 10, 10)
                )
        );

        transactionRepository.save(
                new Transaction(
                        "Despesa abaixo do mínimo",
                        new BigDecimal("25.00"),
                        TransactionType.DESPESA,
                        LocalDate.of(2026, 10, 12)
                )
        );

        transactionRepository.save(
                new Transaction(
                        "Despesa outubro A",
                        new BigDecimal("80.00"),
                        TransactionType.DESPESA,
                        LocalDate.of(2026, 10, 15)
                )
        );

        transactionRepository.save(
                new Transaction(
                        "Despesa acima do máximo",
                        new BigDecimal("250.00"),
                        TransactionType.DESPESA,
                        LocalDate.of(2026, 10, 18)
                )
        );

        transactionRepository.save(
                new Transaction(
                        "Despesa fora do período",
                        new BigDecimal("100.00"),
                        TransactionType.DESPESA,
                        LocalDate.of(2026, 9, 30)
                )
        );

        transactionRepository.save(
                new Transaction(
                        "Despesa outubro B",
                        new BigDecimal("150.00"),
                        TransactionType.DESPESA,
                        LocalDate.of(2026, 10, 20)
                )
        );

        mockMvc.perform(get("/api/transactions"
                        + "?type=DESPESA"
                        + "&startDate=2026-10-01"
                        + "&endDate=2026-10-31"
                        + "&minAmount=50"
                        + "&maxAmount=200"
                        + "&page=0"
                        + "&size=1"
                        + "&sort=id,asc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].description")
                        .value("Despesa outubro A"))
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(1))
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.totalPages").value(2));

        mockMvc.perform(get("/api/transactions"
                        + "?type=DESPESA"
                        + "&startDate=2026-10-01"
                        + "&endDate=2026-10-31"
                        + "&minAmount=50"
                        + "&maxAmount=200"
                        + "&page=1"
                        + "&size=1"
                        + "&sort=id,asc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].description")
                        .value("Despesa outubro B"))
                .andExpect(jsonPath("$.page").value(1))
                .andExpect(jsonPath("$.size").value(1))
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.totalPages").value(2));

    }

    @Test
    void shouldRejectInvalidAmountFilterFormat() throws Exception {

        mockMvc.perform(get("/api/transactions?minAmount=abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.minAmount")
                        .value("deve ser um valor monetário válido"));

        mockMvc.perform(get("/api/transactions?maxAmount=abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.maxAmount")
                        .value("deve ser um valor monetário válido"));

    }

    @Test
    void shouldRejectTransactionWithMoreThanFourteenIntegerDigits() throws Exception {
        String requestBody = """
            {
                "description": "Teste limite de dígitos",
                "amount": 100000000000000.00,
                "type": "DESPESA",
                "date": "2026-10-25"
            }
            """;

        mockMvc.perform(post("/api/transactions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.amount")
                        .value("deve ter no máximo 14 dígitos inteiros e 2 casas decimais"));
    }

    @Test
    void shouldAcceptTransactionAtMaximumAllowedAmount() throws Exception {
        String requestBody = """
            {
                "description": "Teste valor máximo permitido",
                "amount": 99999999999999.99,
                "type": "RECEITA",
                "date": "2026-10-25"
            }
            """;

        mockMvc.perform(post("/api/transactions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.description")
                        .value("Teste valor máximo permitido"))
                .andExpect(jsonPath("$.amount")
                        .value(99999999999999.99));
    }
}
