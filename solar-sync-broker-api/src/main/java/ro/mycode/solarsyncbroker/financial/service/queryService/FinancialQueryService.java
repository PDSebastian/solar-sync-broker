package ro.mycode.solarsyncbroker.financial.service.queryService;

import ro.mycode.solarsyncbroker.financial.dtos.FinancialtransactionResponseToDto;
import ro.mycode.solarsyncbroker.financial.model.FinancialTransaction;
import java.util.List;

public interface FinancialQueryService {
    List<FinancialtransactionResponseToDto> getTransactionsByHouseId(Long houseId, String username);
    List<FinancialTransaction> getAllTransactions();
}