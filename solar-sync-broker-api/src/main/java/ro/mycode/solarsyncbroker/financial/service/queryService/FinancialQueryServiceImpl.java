package ro.mycode.solarsyncbroker.financial.service.queryService;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ro.mycode.solarsyncbroker.financial.dtos.FinancialtransactionResponseToDto;
import ro.mycode.solarsyncbroker.financial.mapper.FinancialMapper;
import ro.mycode.solarsyncbroker.financial.model.FinancialTransaction;
import ro.mycode.solarsyncbroker.house.exceptions.HouseAccessDeniedException;
import ro.mycode.solarsyncbroker.house.exceptions.HouseNotFoundException;
import ro.mycode.solarsyncbroker.house.model.House;
import ro.mycode.solarsyncbroker.house.repository.HouseRepository;
import ro.mycode.solarsyncbroker.users.exceptions.UserNotFoundException;
import ro.mycode.solarsyncbroker.users.model.User;
import ro.mycode.solarsyncbroker.users.model.UserType;
import ro.mycode.solarsyncbroker.users.repository.UserRepository;
import ro.mycode.solarsyncbroker.financial.repository.FinancialTransactionRepository;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class FinancialQueryServiceImpl implements FinancialQueryService {

    private final FinancialTransactionRepository transactionRepository;
    private final HouseRepository houseRepository;
    private final UserRepository userRepository;

    public FinancialQueryServiceImpl(FinancialTransactionRepository transactionRepository,
                                     HouseRepository houseRepository,
                                     UserRepository userRepository) {
        this.transactionRepository = transactionRepository;
        this.houseRepository = houseRepository;
        this.userRepository = userRepository;
    }

    @Override
    public List<FinancialtransactionResponseToDto> getTransactionsByHouseId(Long houseId, String username) {
        User user = userRepository.findByEmail(username).orElseThrow(UserNotFoundException::new);
        House house = houseRepository.findById(houseId).orElseThrow(HouseNotFoundException::new);
        validateHouseAccess(user, house);

        return transactionRepository.findByHouseId(houseId).stream()
                .map(FinancialMapper::financialTransactionToResponse)
                .toList();
    }

    private void validateHouseAccess(User user, House house) {
        if (user.getUserType() == UserType.ADMIN || user.getUserType() == UserType.OPERATOR) {
            return;
        }
        if (!houseRepository.existsByIdAndOwner_Email(house.getId(), user.getEmail())) {
            throw new HouseAccessDeniedException();
        }
    }

    @Override
    public List<FinancialTransaction> getAllTransactions() {
        return transactionRepository.findAll();
    }
}
