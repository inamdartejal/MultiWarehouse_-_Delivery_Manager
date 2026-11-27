package handler;

import com.sun.net.httpserver.*;
import data.DataStore;
import model.DeliveryProfile;
import model.User;
import java.io.IOException;

public class ProfileHandler implements HttpHandler {

    @Override
    public void handle(HttpExchange ex) throws IOException {
        if (BaseHandler.handleOptions(ex)) return;

        String method = ex.getRequestMethod().toUpperCase();
        String token = BaseHandler.getToken(ex);
        User user = DataStore.getUserFromToken(token);

        if (user == null) {
            BaseHandler.sendResponse(ex, 401, "{\"error\":\"Unauthorized\"}");
            return;
        }

        try {
            if (method.equals("GET")) {
                DeliveryProfile profile = DataStore.getOrCreateDeliveryProfile(user);
                BaseHandler.sendResponse(ex, 200, profile.toJSON());
            } else if (method.equals("PUT")) {
                handleUpdateProfile(ex, user);
            } else {
                BaseHandler.sendResponse(ex, 405, "{\"error\":\"Method not allowed\"}");
            }
        } catch (Exception e) {
            BaseHandler.sendResponse(ex, 500, "{\"error\":\"Server error: " + e.getMessage() + "\"}");
        }
    }

    private void handleUpdateProfile(HttpExchange ex, User user) throws IOException {
        String body = BaseHandler.readBody(ex);
        DeliveryProfile profile = DataStore.getOrCreateDeliveryProfile(user);

        String name = BaseHandler.extract(body, "name").trim();
        String email = BaseHandler.extract(body, "email").trim();
        String contact = BaseHandler.extract(body, "contact").trim();
        String address = BaseHandler.extract(body, "address").trim();
        String photo = BaseHandler.extract(body, "photo").trim();
        String vehicleType = BaseHandler.extract(body, "vehicleType").trim();
        String vehicleNumber = BaseHandler.extract(body, "vehicleNumber").trim();
        String joiningDate = BaseHandler.extract(body, "joiningDate").trim();

        if (name.isEmpty() || email.isEmpty()) {
            BaseHandler.sendResponse(ex, 400, "{\"error\":\"Name and email are required\"}");
            return;
        }

        for (User u : DataStore.users) {
            if (u.id != user.id && u.email.equalsIgnoreCase(email)) {
                BaseHandler.sendResponse(ex, 400, "{\"error\":\"Email already in use\"}");
                return;
            }
        }

        profile.name = name;
        profile.email = email;
        profile.contact = contact;
        profile.address = address;
        if (body.contains("\"photo\"")) {
            profile.photo = photo;
        }
        profile.vehicleType = vehicleType;
        profile.vehicleNumber = vehicleNumber;
        profile.joiningDate = joiningDate;

        user.name = name;
        user.email = email;

        DataStore.saveUsers();
        DataStore.saveDeliveryProfiles();
        BaseHandler.sendResponse(ex, 200, profile.toJSON());
    }
}
