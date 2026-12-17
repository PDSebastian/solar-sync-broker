package ro.mycode.solarsyncbroker.house.service.queryService;

import org.springframework.stereotype.Component;
import ro.mycode.solarsyncbroker.house.dtos.HouseResponse;
import ro.mycode.solarsyncbroker.house.exceptions.HouseAccessDeniedException;
import ro.mycode.solarsyncbroker.house.exceptions.HouseNotFoundException;
import ro.mycode.solarsyncbroker.house.mapper.HouseMapper;
import ro.mycode.solarsyncbroker.house.model.House;
import ro.mycode.solarsyncbroker.house.repository.HouseRepository;
import ro.mycode.solarsyncbroker.users.exceptions.UserNotFoundException;
import ro.mycode.solarsyncbroker.users.model.User;
import ro.mycode.solarsyncbroker.users.model.UserType;
import ro.mycode.solarsyncbroker.users.repository.UserRepository;

import java.util.List;

@Component
public class HouseQueryServiceImpl implements HouseQueryService {

    HouseRepository houseRepository;
    UserRepository userRepository;

    public HouseQueryServiceImpl(HouseRepository houseRepository, UserRepository userRepository) {
        this.houseRepository = houseRepository;
        this.userRepository = userRepository;
    }

    @Override
    public List<HouseResponse> getAllHouses() {
        return houseRepository.findAll().stream()
                .map(HouseMapper::houseToHouseResponse)
                .toList();
    }

    @Override
    public List<HouseResponse> getHousesForCaller(String email) {
        User caller = userRepository.findByEmail(email).orElseThrow(UserNotFoundException::new);
        List<House> houses = (caller.getUserType() == UserType.ADMIN || caller.getUserType() == UserType.OPERATOR)
                ? houseRepository.findAll()
                : houseRepository.findAllByOwner_Email(email);
        return houses.stream().map(HouseMapper::houseToHouseResponse).toList();
    }

    @Override
    public HouseResponse getHouseById(Long id) {
        House h = houseRepository.findById(id).orElseThrow(() -> new HouseNotFoundException());
        return HouseMapper.houseToHouseResponse(h);
    }

    @Override
    public HouseResponse getHouseForCaller(Long id, String email) {
        User caller = userRepository.findByEmail(email).orElseThrow(UserNotFoundException::new);
        House h = houseRepository.findById(id).orElseThrow(() -> new HouseNotFoundException());

        if (caller.getUserType() != UserType.ADMIN && !h.getOwner().getId().equals(caller.getId())) {
            throw new HouseAccessDeniedException();
        }

        return HouseMapper.houseToHouseResponse(h);
    }

    public void checkHouseAccess(String email, Long houseId) {
        User user = userRepository.findByEmail(email).orElseThrow(HouseAccessDeniedException::new);

        if (user.getUserType() == UserType.ADMIN || user.getUserType() == UserType.OPERATOR) {
            return;
        }

        boolean isOwner = houseRepository.existsByIdAndOwner_Email(houseId, email);
        if (!isOwner) {
            throw new HouseAccessDeniedException();
        }
    }



}