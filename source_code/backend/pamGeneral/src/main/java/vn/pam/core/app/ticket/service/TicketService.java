package vn.pam.core.app.ticket.service;

import vn.pam.config.security.AuthUser;
import vn.pam.core.app.ticket.model.CheckInSdo;

public interface TicketService {

    CheckInSdo checkIn(String qrCode, AuthUser checker);
}
