package com.microloan.application.service;
import com.microloan.domain.entity.*;
import com.microloan.domain.enums.*;
import com.microloan.domain.repository.*;
import com.opencsv.CSVReader;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import java.io.*;
import java.math.BigDecimal;
import java.nio.file.*;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.regex.*;

@Service @RequiredArgsConstructor @Slf4j
public class BankStatementService {
    private final BankStatementRepository documentRepository;
    private final BankTransactionRepository transactionRepository;
    private final UserRepository userRepository;

    @Value("${app.storage.upload-dir:/var/microloan/uploads}") private String uploadDir;

    private static final List<String> SALARY_KW  = List.of("SALARY","PAYROLL","REMUNERATION","WAGES","NETT PAY","NETT SALARY","MONTHLY PAY","EMOLUMENTS");
    private static final List<String> RENT_KW    = List.of("RENT","LEASE","PROPERTY","LANDLORD","ACCOMMODATION","LETTING");
    private static final List<String> SUB_KW     = List.of("NETFLIX","DSTV","SHOWMAX","SPOTIFY","AMAZON","APPLE","GOOGLE","DROPBOX","MICROSOFT");
    private static final List<String> LOAN_KW    = List.of("LOAN REPAYMENT","BOND","INSTALMENT","VEHICLE FINANCE","HOME LOAN","EMI");
    private static final List<String> GROCERY_KW = List.of("CHECKERS","SHOPRITE","WOOLWORTHS","PICK N PAY","SPAR","FOOD","GROCERY");
    private static final List<String> TRANS_KW   = List.of("FUEL","ENGEN","BP ","SHELL","CALTEX","UBER","BOLT","TAXI","PARKING","GAUTRAIN");
    private static final List<String> INS_KW     = List.of("INSURANCE","ASSURANCE","DISCOVERY","MOMENTUM","OLD MUTUAL","SANLAM","MEDICAL AID","FUNERAL");

    @Transactional
    public BankStatementDocument upload(UUID userId, MultipartFile file, int year, int month) {
        User user = userRepository.findById(userId).orElseThrow(() -> new IllegalArgumentException("User not found"));
        if (documentRepository.existsByUserIdAndPeriodYearAndPeriodMonth(userId, year, month))
            throw new IllegalArgumentException("Statement for " + year + "/" + month + " already uploaded");
        String fileType = file.getOriginalFilename() != null && file.getOriginalFilename().toLowerCase().endsWith(".csv") ? "CSV" : "PDF";
        String storedPath = storeFile(file, userId, year, month);
        BankStatementDocument doc = BankStatementDocument.builder()
            .user(user).originalFileName(file.getOriginalFilename()).storedFilePath(storedPath)
            .fileType(fileType).fileSizeBytes(file.getSize()).periodMonth(month).periodYear(year)
            .processingStatus(DocumentStatus.PENDING).build();
        doc = documentRepository.save(doc);
        processAsync(doc.getId());
        return doc;
    }

    @Async @Transactional
    public void processAsync(UUID documentId) {
        BankStatementDocument doc = documentRepository.findById(documentId).orElseThrow();
        try {
            doc.setProcessingStatus(DocumentStatus.PROCESSING);
            documentRepository.save(doc);
            List<BankTransaction> txns = "CSV".equals(doc.getFileType()) ? parseCsv(doc) : parsePdf(doc);
            transactionRepository.saveAll(txns);
            doc.setTransactionsExtracted(txns.size());
            doc.setProcessingStatus(DocumentStatus.COMPLETED);
            doc.setProcessedAt(LocalDateTime.now());
            log.info("Processed {} transactions from doc {}", txns.size(), documentId);
        } catch (Exception e) {
            log.error("Failed to process doc {}: {}", documentId, e.getMessage(), e);
            doc.setProcessingStatus(DocumentStatus.FAILED);
            doc.setProcessingError(e.getMessage());
        }
        documentRepository.save(doc);
    }

    private List<BankTransaction> parsePdf(BankStatementDocument doc) throws IOException {
        try (PDDocument pdf = PDDocument.load(new File(doc.getStoredFilePath()))) {
            PDFTextStripper s = new PDFTextStripper();
            return parseLines(doc, s.getText(pdf).split("\n"));
        }
    }

    private List<BankTransaction> parseCsv(BankStatementDocument doc) throws Exception {
        List<BankTransaction> result = new ArrayList<>();
        try (CSVReader reader = new CSVReader(new FileReader(doc.getStoredFilePath()))) {
            String[] headers = reader.readNext();
            Map<String, Integer> idx = new HashMap<>();
            for (int i = 0; i < headers.length; i++) idx.put(headers[i].trim().toLowerCase(), i);
            String[] line;
            while ((line = reader.readNext()) != null) {
                try { BankTransaction tx = parseCsvLine(doc, idx, line); if (tx != null) result.add(tx); }
                catch (Exception e) { log.debug("Skipping CSV line: {}", Arrays.toString(line)); }
            }
        }
        return result;
    }

    private List<BankTransaction> parseLines(BankStatementDocument doc, String[] lines) {
        List<BankTransaction> result = new ArrayList<>();
        Pattern p = Pattern.compile("(\\d{1,2}[/-]\\d{1,2}[/-]\\d{2,4})\\s+(.+?)\\s+(\\d[\\d,.]*)(?:\\s+(\\d[\\d,.]*))?(?:\\s+(-?\\d[\\d,.]*))?");
        for (String line : lines) {
            Matcher m = p.matcher(line.trim());
            if (m.find()) {
                try {
                    LocalDate date = parseDate(m.group(1));
                    String desc = m.group(2).trim();
                    String g3 = m.group(3), g4 = m.group(4), g5 = m.group(5);
                    BigDecimal amount; String direction; BigDecimal balance = g5 != null ? parseMoney(g5) : null;
                    if (g4 != null) { amount = parseMoney(g4); direction = "CREDIT"; }
                    else { amount = parseMoney(g3); direction = "DEBIT"; }
                    if (date != null) result.add(buildTx(doc, date, desc, amount, balance, direction));
                } catch (Exception ignored) {}
            }
        }
        return result;
    }

    private BankTransaction parseCsvLine(BankStatementDocument doc, Map<String, Integer> idx, String[] vals) {
        LocalDate date = parseDate(getCol(vals, idx, "date", "transaction date", "trans date"));
        String desc = getCol(vals, idx, "description", "narrative", "reference", "details");
        String debitStr = getCol(vals, idx, "debit", "debit amount", "withdrawal");
        String creditStr = getCol(vals, idx, "credit", "credit amount", "deposit");
        String balStr = getCol(vals, idx, "balance", "running balance", "closing balance");
        if (date == null || desc == null) return null;
        String direction; BigDecimal amount;
        if (debitStr != null && !debitStr.isBlank() && !"0".equals(debitStr.trim()))
            { direction = "DEBIT"; amount = parseMoney(debitStr); }
        else if (creditStr != null && !creditStr.isBlank() && !"0".equals(creditStr.trim()))
            { direction = "CREDIT"; amount = parseMoney(creditStr); }
        else return null;
        return buildTx(doc, date, desc, amount, balStr != null ? parseMoney(balStr) : null, direction);
    }

    private BankTransaction buildTx(BankStatementDocument doc, LocalDate date, String desc,
                                    BigDecimal amount, BigDecimal balance, String direction) {
        TransactionCategory cat = classify(desc, amount, direction);
        return BankTransaction.builder().document(doc).user(doc.getUser())
            .transactionDate(date).description(desc).amount(amount.abs())
            .runningBalance(balance).direction(direction).category(cat)
            .isSalary(cat == TransactionCategory.SALARY)
            .isRecurring(cat == TransactionCategory.RENT || cat == TransactionCategory.SUBSCRIPTION
                || cat == TransactionCategory.INSURANCE || cat == TransactionCategory.LOAN_REPAYMENT)
            .isOverdraft(balance != null && balance.compareTo(BigDecimal.ZERO) < 0)
            .merchantName(desc.split("\\s+")[0]).build();
    }

    public TransactionCategory classify(String description, BigDecimal amount, String direction) {
        String u = description.toUpperCase();
        if ("CREDIT".equals(direction) && SALARY_KW.stream().anyMatch(u::contains)) return TransactionCategory.SALARY;
        if (RENT_KW.stream().anyMatch(u::contains)) return TransactionCategory.RENT;
        if (INS_KW.stream().anyMatch(u::contains)) return TransactionCategory.INSURANCE;
        if (LOAN_KW.stream().anyMatch(u::contains)) return TransactionCategory.LOAN_REPAYMENT;
        if (SUB_KW.stream().anyMatch(u::contains)) return TransactionCategory.SUBSCRIPTION;
        if (GROCERY_KW.stream().anyMatch(u::contains)) return TransactionCategory.GROCERIES;
        if (TRANS_KW.stream().anyMatch(u::contains)) return TransactionCategory.TRANSPORT;
        return TransactionCategory.OTHER;
    }

    private BigDecimal parseMoney(String v) {
        if (v == null || v.isBlank()) return BigDecimal.ZERO;
        try { return new BigDecimal(v.replaceAll("[^0-9.-]", "").replace(",", "")).abs(); }
        catch (Exception e) { return BigDecimal.ZERO; }
    }

    private LocalDate parseDate(String v) {
        if (v == null || v.isBlank()) return null;
        List<DateTimeFormatter> fmts = List.of(
            DateTimeFormatter.ofPattern("dd/MM/yyyy"), DateTimeFormatter.ofPattern("d/M/yyyy"),
            DateTimeFormatter.ofPattern("dd-MM-yyyy"), DateTimeFormatter.ofPattern("yyyy-MM-dd"),
            DateTimeFormatter.ofPattern("dd MMM yyyy"), DateTimeFormatter.ofPattern("d MMM yy"));
        for (DateTimeFormatter fmt : fmts) {
            try { return LocalDate.parse(v.trim(), fmt); } catch (Exception ignored) {}
        }
        return null;
    }

    private String getCol(String[] vals, Map<String, Integer> idx, String... keys) {
        for (String k : keys) { Integer i = idx.get(k); if (i != null && i < vals.length) return vals[i]; }
        return null;
    }

    private String storeFile(MultipartFile file, UUID userId, int year, int month) {
        try {
            Path dir = Paths.get(uploadDir, userId.toString(), year + "-" + month);
            Files.createDirectories(dir);
            String name = UUID.randomUUID() + "_" + file.getOriginalFilename();
            Path path = dir.resolve(name);
            Files.write(path, file.getBytes());
            return path.toString();
        } catch (IOException e) { throw new RuntimeException("Failed to store file: " + e.getMessage(), e); }
    }
}
