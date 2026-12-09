package vn.pam.core.app.admin.service;

import vn.pam.common.model.PatchBody;
import vn.pam.core.app.admin.model.*;

import java.util.List;

/** Nhà xe, loại xe, xe, tuyến (dropdown). */
public interface AdminFleetService {

    List<OperatorSdo> operators();

    OperatorDetailSdo operatorDetail(Integer operatorId);

    OperatorSdo createOperator(OperatorSdi sdi);

    OperatorSdo updateOperator(Integer operatorId, PatchBody body);

    List<AdminRouteSdo> routes();

    List<AdminVehicleSdo> vehicles();

    List<VehicleTypeSdo> vehicleTypes();

    /** created=false khi tên loại xe đã tồn tại (trả về bản cũ, HTTP 200). */
    VehicleTypeResult createVehicleType(VehicleTypeSdi sdi);

    AdminVehicleSdo createVehicle(VehicleSdi sdi);

    void deleteVehicle(Integer vehicleId);

    record VehicleTypeResult(VehicleTypeSdo vehicleType, boolean created) {
    }
}
