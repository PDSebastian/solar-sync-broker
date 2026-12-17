package ro.mycode.solarsyncbroker.financial.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import ro.mycode.solarsyncbroker.financial.dtos.FinancialtransactionResponseToDto;
import ro.mycode.solarsyncbroker.financial.mapper.FinancialMapper;
import ro.mycode.solarsyncbroker.financial.model.FinancialTransaction;
import ro.mycode.solarsyncbroker.financial.service.queryService.FinancialQueryService;

import java.security.Principal;
import java.util.List;

@RestController
@RequestMapping("/houses")
public class FinancialController {

    private final FinancialQueryService financialQueryService;

    public FinancialController(FinancialQueryService financialQueryService) {
        this.financialQueryService = financialQueryService;
    }

    @GetMapping("/{id}/financial-summary")
    @PreAuthorize("hasAuthority('FINANCIAL_VIEW')")
    public ResponseEntity<List<FinancialtransactionResponseToDto>> getHouseFinancialSummary(
            @PathVariable Long id, Principal principal) {
        return ResponseEntity.ok(financialQueryService.getTransactionsByHouseId(id, principal.getName()));
    }

    @GetMapping("/community/financial-summary")
    @PreAuthorize("hasAuthority('COMMUNITY_VIEW')")
    public ResponseEntity<List<FinancialtransactionResponseToDto>> getCommunityFinancialSummary() {
        List<FinancialTransaction> allTransactions = financialQueryService.getAllTransactions();

        return ResponseEntity.ok(allTransactions.stream()
                .map(FinancialMapper::financialTransactionToResponse)
                .toList());
    }
}
