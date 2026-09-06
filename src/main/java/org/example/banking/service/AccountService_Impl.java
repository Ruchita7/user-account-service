package org.example.banking.service;

import jakarta.persistence.EntityNotFoundException;
import lombok.AllArgsConstructor;
import org.example.banking.dto.AccountDTO;
import org.example.banking.entity.Account;
import org.example.banking.entity.ProcessedRequest;
import org.example.banking.entity.User;
import org.example.banking.repository.AccountRepository;
import org.example.banking.repository.ProcessedRequestRepository;
import org.example.banking.repository.UserRepository;
import org.modelmapper.ModelMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@AllArgsConstructor
public class AccountService_Impl implements AccountService{

    private AccountRepository accountRepository;
    private UserRepository userRepository;
    private ProcessedRequestRepository processedRequestRepository;

    private ModelMapper modelMapper;

    @Override
    public AccountDTO findByAccount(UUID uuid) {
        Optional<Account> accountOptional = accountRepository.findById(uuid);
        return modelMapper.map(accountOptional, AccountDTO.class);
    }

    @Override
    public AccountDTO findByUserName(String userName) {
        Account account = accountRepository.findByUserName(userName);
        return modelMapper.map(account, AccountDTO.class);
    }

    @Override
    public AccountDTO createAccount(AccountDTO accountDTO) {
        User user = userRepository.findById(accountDTO.getUserId()).orElseThrow(() -> new EntityNotFoundException("User not found" + accountDTO.getUserId()));
        Account account = modelMapper.map(accountDTO, Account.class);
        account.setUser(user);
        Account savedAccount = accountRepository.save(account);
        AccountDTO result = modelMapper.map(savedAccount, AccountDTO.class);
        return result;
    }

    @Override
    public List<AccountDTO> findAllAccounts() {
       List<Account> accounts =  accountRepository.findAll();
       return accounts.stream().map(account -> modelMapper.map(account,AccountDTO.class)).collect(Collectors.toList());
    }

    @Override
    public AccountDTO findByAccountNumber(String accountNumber) {
        return accountRepository.findByAccountNumber(accountNumber).map(account ->
                modelMapper.map(account, AccountDTO.class)).orElseThrow(()-> new EntityNotFoundException("Account Number not found" + accountNumber));
    }

    @Override
    public AccountDTO updateAccount(UUID accountId, AccountDTO accountDTO)  {
        Account account = accountRepository.findById(accountId).orElseThrow(() -> new EntityNotFoundException("Account not found " + accountId));
        account.setAccountNumber(accountDTO.getAccountNumber());
        account.setBalance(accountDTO.getBalance());
        account.setUpdatedOn(accountDTO.getUpdatedOn());
        account.setAccountId(accountId);
        account.setAccountType(accountDTO.getAccountType());
        accountRepository.save(account);
        return modelMapper.map(account, AccountDTO.class);
    }

    @Override
    public void deleteAccount(UUID accountId) {
        Account account = accountRepository.findById(accountId).orElseThrow(() -> new EntityNotFoundException("Account id not found" + accountId));
        accountRepository.delete(account);
    }

    @Override
    public BigDecimal findBalanceByAccountNumber(String accountNumber) {
         AccountDTO accountDTO =  accountRepository.findByAccountNumber(accountNumber).map(account ->
                modelMapper.map(account, AccountDTO.class)).orElseThrow(()-> new EntityNotFoundException("Account Number not found"+ accountNumber));
        return accountDTO.getBalance();
    }

    @Override
    @Transactional
    public AccountDTO debitAccount(String accountNumber, BigDecimal amount, String idempotencyKey) {
        Account account = accountRepository.findByAccountNumber(accountNumber).orElseThrow(() ->
                new EntityNotFoundException("Account not found: " + accountNumber));
        if (alreadyApplied(idempotencyKey)) {
            return modelMapper.map(account, AccountDTO.class);
        }
        if (account.getBalance().compareTo(amount) < 0) {
            throw new IllegalStateException("Insufficient balance");
        }
        account.setBalance(account.getBalance().subtract(amount));
        Account updatedAccount = accountRepository.save(account);
        markApplied(idempotencyKey);
        return modelMapper.map(updatedAccount, AccountDTO.class);
    }

    @Override
    @Transactional
    public AccountDTO credit(String accountNumber, BigDecimal amount, String idempotencyKey) {
        Account account = accountRepository.findByAccountNumber(accountNumber).orElseThrow(() ->
                new EntityNotFoundException("Account not found: " + accountNumber));
        if (alreadyApplied(idempotencyKey)) {
            return modelMapper.map(account, AccountDTO.class);
        }
        account.setBalance(account.getBalance().add(amount));
        Account updatedAccount = accountRepository.save(account);
        markApplied(idempotencyKey);
        return modelMapper.map(updatedAccount, AccountDTO.class);
    }

    private boolean alreadyApplied(String idempotencyKey) {
        return idempotencyKey != null && processedRequestRepository.existsById(idempotencyKey);
    }

    /**
     * Records the key in the same transaction as the balance change. If two requests with
     * the same key race, the second insert hits the primary-key constraint and that whole
     * transaction rolls back — including its balance change — so the effect is applied once.
     */
    private void markApplied(String idempotencyKey) {
        if (idempotencyKey != null) {
            processedRequestRepository.save(new ProcessedRequest(idempotencyKey, Instant.now()));
        }
    }
}
