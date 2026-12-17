package ro.mycode.solarsyncbroker.battery.service.commandService;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ro.mycode.solarsyncbroker.battery.command.model.CommandExecution;
import ro.mycode.solarsyncbroker.battery.exceptions.BatterySocLimitException;
import ro.mycode.solarsyncbroker.battery.mapper.CommandExecutionMapper;
import ro.mycode.solarsyncbroker.battery.dtos.*;
import ro.mycode.solarsyncbroker.battery.exceptions.BatteryNotFoundException;
import ro.mycode.solarsyncbroker.battery.mapper.BatteryMapper;
import ro.mycode.solarsyncbroker.battery.model.Battery;
import ro.mycode.solarsyncbroker.battery.repository.BatteryRepository;
import ro.mycode.solarsyncbroker.battery.repository.CommandExecutionRepository;
import ro.mycode.solarsyncbroker.house.exceptions.HouseAccessDeniedException;
import ro.mycode.solarsyncbroker.house.exceptions.HouseNotFoundException;
import ro.mycode.solarsyncbroker.house.model.House;
import ro.mycode.solarsyncbroker.house.repository.HouseRepository;
import ro.mycode.solarsyncbroker.users.exceptions.UserNotFoundException;
import ro.mycode.solarsyncbroker.users.model.User;
import ro.mycode.solarsyncbroker.users.model.UserType;
import ro.mycode.solarsyncbroker.users.repository.UserRepository;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class BatteryCommandServiceImpl implements BatteryCommandService {

    // Must match DEFAULT_CAPACITY_KWH in BatteryCommandValidatorImpl until capacity is stored per battery.
    private static final double CAPACITY_KWH = 10.0;
    private static final double COMMAND_DELTA_HOURS = 1.0;
    private static final String STATUS_SUCCESS = "SUCCESS";

    private final BatteryRepository batteryRepository;
    private final BatteryCommandValidator validator;
    private final CommandExecutionRepository repository;
    private final HouseRepository houseRepository;
    private final UserRepository userRepository;


    public BatteryCommandServiceImpl(BatteryRepository batteryRepository,
                                     BatteryCommandValidator validator,
                                     CommandExecutionRepository repository,
                                     HouseRepository houseRepository,
                                     UserRepository userRepository) {
        this.batteryRepository = batteryRepository;
        this.validator = validator;
        this.repository = repository;
        this.houseRepository = houseRepository;
        this.userRepository = userRepository;
    }
    private void validateHouseAccess(User user, House house) {
        if (user.getUserType() == UserType.ADMIN || user.getUserType() == UserType.OPERATOR) {
            return;
        }
        boolean isOwner = houseRepository.existsByIdAndOwner_Email(house.getId(), user.getEmail());
        if (!isOwner) {
            throw new HouseAccessDeniedException();
        }

    }


    @Override
    public BatteryResponse updateConfiguration(Long houseId, BatteryConfigurationRequest request, String username) {
       User user=userRepository.findByEmail(username).orElseThrow(()->new UserNotFoundException());
       House house=houseRepository.findById(houseId).orElseThrow(()->new HouseNotFoundException());

       validateHouseAccess(user,house);
       Battery battery= batteryRepository.findBatteryByHouseId(houseId).orElseThrow(()->new BatteryNotFoundException());
       if(request.maxChargePowerKw()!=null){
           battery.setMaxChargePowerKw(request.maxChargePowerKw());

       }
       if(request.maxDischargePowerKw()!=null){
           battery.setMaxDischargePowerKw(request.maxDischargePowerKw());
       }
       Battery savedBattery=batteryRepository.save(battery);
       return BatteryMapper.batterytoBatteryResponse(savedBattery);


    }

    @Override
    public Battery applyCommand(Battery battery, BatteryCommand command, double deltaHours) {
        validator.validate(battery, command, deltaHours);

        double efficiency = battery.getEfficientyPercent() / 100.0;
        double socDelta = 0.0;
        if (command.action() == BatteryAction.CHARGE) {
            socDelta = (command.powerKw() * deltaHours * efficiency / CAPACITY_KWH) * 100.0;
        } else if (command.action() == BatteryAction.DISCHARGE) {
            socDelta = -(command.powerKw() * deltaHours / efficiency / CAPACITY_KWH) * 100.0;
        }
        battery.setSocPercent(battery.getSocPercent() + socDelta);
        return batteryRepository.save(battery);
    }

    @Override
    @Transactional
    public CommandExecutionResponse executeCommand(Long houseId, BatteryCommandRequest request, String username) {
        User user = userRepository.findByEmail(username).orElseThrow(UserNotFoundException::new);
        House house = houseRepository.findById(houseId).orElseThrow(HouseNotFoundException::new);
        validateHouseAccess(user, house);

        Battery battery = batteryRepository.findBatteryByHouseId(houseId).orElseThrow(BatteryNotFoundException::new);

        BatteryCommand command = toCommand(battery, request);
        Battery updated = applyCommand(battery, command, COMMAND_DELTA_HOURS);

        CommandExecution execution = CommandExecution.builder()
                .house(house)
                .commandType(request.commandType().name())
                .powerKw(command.powerKw())
                .status(STATUS_SUCCESS)
                .socAfterPercent(updated.getSocPercent())
                .executedBy(username)
                .createdAt(LocalDateTime.now())
                .build();

        return CommandExecutionMapper.commandExecutionToResponse(repository.save(execution));
    }

    /**
     * Translates "reach targetSoc" into the power needed over one command step,
     * capped at the battery's configured limit. A target on the wrong side of the
     * current SoC for the requested action is rejected; a target equal to the
     * current SoC is a successful 0 kW command.
     */
    private BatteryCommand toCommand(Battery battery, BatteryCommandRequest request) {
        BatteryAction action = request.commandType();
        if (action == BatteryAction.IDLE) {
            return new BatteryCommand(BatteryAction.IDLE, 0.0);
        }

        double soc = battery.getSocPercent();
        double target = request.targetSoc();
        double efficiency = battery.getEfficientyPercent() / 100.0;

        if (action == BatteryAction.CHARGE) {
            if (target < soc) {
                throw new BatterySocLimitException();
            }
            double needed = (target - soc) / 100.0 * CAPACITY_KWH / (COMMAND_DELTA_HOURS * efficiency);
            return new BatteryCommand(action, Math.min(needed, battery.getMaxChargePowerKw()));
        }

        if (target > soc) {
            throw new BatterySocLimitException();
        }
        double needed = (soc - target) / 100.0 * CAPACITY_KWH * efficiency / COMMAND_DELTA_HOURS;
        return new BatteryCommand(action, Math.min(needed, battery.getMaxDischargePowerKw()));
    }

    @Override
    @Transactional(readOnly = true)
    public List<CommandExecutionResponse> getCommandsForHouse(Long houseId, String username) {
        User user = userRepository.findByEmail(username).orElseThrow(UserNotFoundException::new);
        House house = houseRepository.findById(houseId).orElseThrow(HouseNotFoundException::new);
        validateHouseAccess(user, house);

        return repository.findByHouseId(houseId).stream()
                .map(CommandExecutionMapper::commandExecutionToResponse)
                .toList();
    }
}
