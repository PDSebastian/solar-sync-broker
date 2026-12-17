package ro.mycode.solarsyncbroker.house.service.queryService;

import ro.mycode.solarsyncbroker.house.dtos.HouseResponse;

import java.util.List;

public interface HouseQueryService {
    List<HouseResponse> getAllHouses();
    List<HouseResponse> getHousesForCaller(String email);
    HouseResponse getHouseById(Long id);
    HouseResponse getHouseForCaller(Long id,String email);
    public void checkHouseAccess(String email, Long houseId);



}
