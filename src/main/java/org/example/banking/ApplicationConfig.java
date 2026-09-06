package org.example.banking;

import org.example.banking.dto.AccountDTO;
import org.example.banking.entity.Account;
import org.modelmapper.Conditions;
import org.modelmapper.ModelMapper;
import org.modelmapper.TypeMap;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/*
    This is a configuration class for the application. It defines a bean for ModelMapper, which is a library used for
    mapping between different object models, such as between entities and DTOs. The ModelMapper bean is configured to
    skip the user field when mapping from AccountDTO to Account, and to map the userId from Account to AccountDTO when
    mapping in the opposite direction. This allows for more control over how the mapping is performed, especially when
     dealing with complex relationships between entities and DTOs.
 */
@Configuration
public class ApplicationConfig {

    @Bean
    public ModelMapper modelMapper() {
        ModelMapper mapper =  new ModelMapper();

        // AccountDTO → Account
        // Start from an EMPTY type map so we can register the skip for `user`
        // BEFORE implicit mappings run. Otherwise ModelMapper implicitly maps
        // AccountDTO.userId → Account.user.userId, and a later skip(setUser)
        // fails with "Not able to skip user, because there are already nested
        // properties mapped: [user.userId.]".
        TypeMap<AccountDTO, Account> accountDTOToAccount =
                mapper.emptyTypeMap(AccountDTO.class, Account.class);
        accountDTOToAccount.setPropertyCondition(Conditions.isNotNull());
        accountDTOToAccount.addMappings(m -> m.skip(Account::setUser));
        accountDTOToAccount.implicitMappings();

        // Account → AccountDTO
        mapper.createTypeMap(Account.class, AccountDTO.class)
                .addMappings(m -> m.map(
                        src -> src.getUser().getUserId(),
                        AccountDTO::setUserId));
        return mapper;
    }
}