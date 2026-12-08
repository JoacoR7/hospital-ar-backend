package com.hospitalar.backend.controller.rest;

import com.hospitalar.backend.business.domain.entity.UserAccount;
import com.hospitalar.backend.business.logic.dto.UserAccountDTO;
import com.hospitalar.backend.business.logic.service.UserAccountService;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/users")
public class UserAccountRestController extends BaseRestController<UserAccount, UserAccountDTO> {
    public UserAccountRestController(UserAccountService userAccountService) {
        super(userAccountService);
    }
}
