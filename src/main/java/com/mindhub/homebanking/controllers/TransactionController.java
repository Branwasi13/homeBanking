package com.mindhub.homebanking.controllers;

import com.itextpdf.text.Document;
import com.itextpdf.text.DocumentException;
import com.itextpdf.text.Font;
import com.itextpdf.text.Paragraph;
import com.itextpdf.text.pdf.PdfPTable;
import com.itextpdf.text.pdf.PdfWriter;
import com.mindhub.homebanking.dtos.FilteredTransactionDTO;
import com.mindhub.homebanking.dtos.request.PaymentsRequest;
import com.mindhub.homebanking.dtos.request.TransactionRequest;
import com.mindhub.homebanking.models.Account;
import com.mindhub.homebanking.models.Card;
import com.mindhub.homebanking.models.Client;
import com.mindhub.homebanking.models.Transaction;
import com.mindhub.homebanking.models.TransactionType;
import com.mindhub.homebanking.services.AccountService;
import com.mindhub.homebanking.services.CardService;
import com.mindhub.homebanking.services.ClientService;
import com.mindhub.homebanking.services.TransactionService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.time.LocalDateTime;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Stream;

import static com.mindhub.homebanking.models.TransactionType.CREDIT;
import static com.mindhub.homebanking.models.TransactionType.DEBIT;

@RestController
public class TransactionController {
    private final AccountService accountService;
    private final TransactionService transactionService;
    private final ClientService clientService;
    private final CardService cardService;

    public TransactionController(
            AccountService accountService,
            TransactionService transactionService,
            ClientService clientService,
            CardService cardService
    ) {
        this.accountService = accountService;
        this.transactionService = transactionService;
        this.clientService = clientService;
        this.cardService = cardService;
    }

    @Transactional
    @PostMapping("/api/clients/current/accounts/transactions")
    public ResponseEntity<Object> newTransaction(@Validated @RequestBody TransactionRequest request, Authentication authentication) {
        Client currentClient = getAuthenticatedClient(authentication);
        Account originAccount = accountService.findByNumber(request.getOriginAccount());
        Account destinationAccount = accountService.findByNumber(request.getDestinyAccount());

        if (request.getOriginAccount().equals(request.getDestinyAccount())) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body("Origin and destination accounts must be different");
        }
        if (originAccount == null) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body("Origin account doesn't exist");
        }
        if (destinationAccount == null) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body("Destination account doesn't exist");
        }
        if (!currentClient.getAccounts().contains(originAccount)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body("Origin account doesn't belong to the authenticated client");
        }
        if (originAccount.getBalance() < request.getAmount()) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body("Not enough money");
        }

        double debitBalance = originAccount.getBalance() - request.getAmount();
        double creditBalance = destinationAccount.getBalance() + request.getAmount();
        Transaction debitTransaction = new Transaction(
                DEBIT,
                -request.getAmount(),
                request.getDescription() + " sent to " + request.getDestinyAccount(),
                LocalDateTime.now(),
                originAccount,
                debitBalance
        );
        Transaction creditTransaction = new Transaction(
                CREDIT,
                request.getAmount(),
                request.getDescription() + " received from " + request.getOriginAccount(),
                LocalDateTime.now(),
                destinationAccount,
                creditBalance
        );

        transactionService.saveTransaction(debitTransaction);
        transactionService.saveTransaction(creditTransaction);
        originAccount.setBalance(debitBalance);
        destinationAccount.setBalance(creditBalance);
        accountService.saveAccount(originAccount);
        accountService.saveAccount(destinationAccount);

        return ResponseEntity.status(HttpStatus.CREATED).build();
    }

    @Transactional
    @PostMapping("/api/clients/current/transactions/payments")
    public ResponseEntity<Object> newPayments(@Validated @RequestBody PaymentsRequest request) {
        Card card = cardService.getCardByNumber(request.getNumber());

        if (card == null) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body("The card number entered is not valid");
        }
        if (!Objects.equals(request.getCardHolder(), card.getCardHolder())) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body("The card holder and the card number do not match");
        }
        if (!Objects.equals(request.getCvv(), card.getCvv())) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body("The card number and the cvv do not match");
        }
        if (!formatCardDate(card).equals(request.getThruDate())) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body("The dates do not belong to an associated card");
        }

        Account originAccount = card.getAccount();
        if (originAccount == null) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body("Account does not exist");
        }
        if (request.getAmount() > originAccount.getBalance()) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body("You have no money in the account");
        }

        double updatedBalance = originAccount.getBalance() - request.getAmount();
        transactionService.saveTransaction(new Transaction(
                TransactionType.DEBIT,
                -request.getAmount(),
                request.getDescription(),
                LocalDateTime.now(),
                originAccount,
                updatedBalance
        ));
        originAccount.setBalance(updatedBalance);
        accountService.saveAccount(originAccount);

        return ResponseEntity.status(HttpStatus.CREATED).body("Success");
    }

    @PostMapping("/api/transactions/filtered")
    public ResponseEntity<Object> getFilteredTransaction(
            @RequestBody FilteredTransactionDTO filteredTransactionDTO,
            Authentication authentication
    ) throws DocumentException, FileNotFoundException {
        Client currentClient = getAuthenticatedClient(authentication);
        Account account = accountService.findByNumber(filteredTransactionDTO.getClientAccount());

        if (account == null) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body("Account does not exist");
        }
        if (!currentClient.getAccounts().contains(account)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body("You cannot request data from an account that isn't yours.");
        }
        if (account.getTransactions() == null || account.getTransactions().isEmpty()) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body("You don't have any transactions in this account.");
        }

        Set<Transaction> transactions = transactionService.filterTransactionsWithDate(
                filteredTransactionDTO.getFromDate(),
                filteredTransactionDTO.getToDate(),
                account
        );
        createPdf(transactions);

        return ResponseEntity.status(HttpStatus.CREATED).body("Transactions exported");
    }

    public void createPdf(Set<Transaction> transactions) throws DocumentException, FileNotFoundException {
        Document document = new Document();
        String route = System.getProperty("user.home");
        PdfWriter.getInstance(document, new FileOutputStream(route + "/Downloads/TransactionInfo.pdf"));
        document.open();

        Font bold = new Font(Font.FontFamily.TIMES_ROMAN, 12, Font.BOLD);
        Paragraph paragraph = new Paragraph("Hello World", bold);
        PdfPTable table = new PdfPTable(4);
        Stream.of("Amount", "Description", "Date", "Type").forEach(table::addCell);

        transactions.forEach(transaction -> {
            table.addCell("$" + transaction.getAmount());
            table.addCell(transaction.getDescription());
            table.addCell(transaction.getDate().toString());
            table.addCell(transaction.getType().toString());
        });

        paragraph.add(table);
        document.add(paragraph);
        document.close();
    }

    private Client getAuthenticatedClient(Authentication authentication) {
        return clientService.getClientByEmail(authentication.getName());
    }

    private String formatCardDate(Card card) {
        int dateYear = card.getFromDate().getYear();
        int dateMonth = card.getFromDate().getMonthValue();
        return dateMonth < 10 ? "0" + dateMonth + "/" + dateYear : dateMonth + "/" + dateYear;
    }
}
