package vn.pam.web.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import vn.pam.config.security.CurrentUser;
import vn.pam.core.app.ticket.model.CheckInSdi;
import vn.pam.core.app.ticket.model.CheckInSdo;
import vn.pam.core.app.ticket.service.TicketService;

@RestController
@RequestMapping("/api/tickets")
@Tag(name = "Tickets", description = "Soát vé QR")
@RequiredArgsConstructor
public class TicketController {

    private final TicketService ticketService;
    private final CurrentUser currentUser;

    // POST /api/tickets/check-in
    @PostMapping("/check-in")
    @Operation(summary = "Tài xế quét QR để check-in hành khách")
    public CheckInSdo checkIn(@RequestBody CheckInSdi sdi) {
        currentUser.assertSelf(sdi.driverId());
        return ticketService.checkIn(sdi.qrCode(), currentUser.get());
    }
}
