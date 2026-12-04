package com.project.loan.c02.loanapplication;

import java.time.Instant;
import org.springframework.stereotype.Service;

/*UC-04 合同模拟签署应用服务。*/
@Service
public class LoanContractService implements SignLoanContractUseCase {
    private final LoanApplicationRepository applicationRepository;
    private final LoanContractRepository contractRepository;

    public LoanContractService(
            LoanApplicationRepository applicationRepository,
            LoanContractRepository contractRepository) {
        this.applicationRepository = applicationRepository;
        this.contractRepository = contractRepository;
    }

    @Override
    public SignLoanContractResult signContract(
            SignLoanContractCommand command) {
        if (command == null || isBlank(command.applicationId())) {
            return SignLoanContractResult.failure(
                    ContractSignStatus.INVALID_INPUT
            );
        }

        String applicationId = command.applicationId().trim();
        LoanApplication application =
                applicationRepository.findById(applicationId);
        if (application == null) {
            return SignLoanContractResult.failure(
                    ContractSignStatus.APPLICATION_NOT_FOUND
            );
        }

        synchronized (application) {
            if (application.getApplicationStatus()
                    != ApplicationStatus.APPROVED) {
                LoanContract existing =
                        contractRepository.findByApplicationId(applicationId);
                if (existing != null
                        || application.getApplicationStatus()
                        == ApplicationStatus.CONTRACT_SIGNED) {
                    return SignLoanContractResult.failure(
                            ContractSignStatus.CONTRACT_ALREADY_SIGNED
                    );
                }
                return SignLoanContractResult.failure(
                        ContractSignStatus.APPLICATION_NOT_APPROVED
                );
            }

            if (contractRepository.findByApplicationId(applicationId)
                    != null) {
                return SignLoanContractResult.failure(
                        ContractSignStatus.CONTRACT_ALREADY_SIGNED
                );
            }

            Instant now = Instant.now();
            LoanContract contract = LoanContract.generate(applicationId, now);
            try {
                contractRepository.save(contract);
                application.markContractSigned(now);
                applicationRepository.save(application);
                return SignLoanContractResult.success(contract);
            } catch (IllegalStateException exception) {
                return SignLoanContractResult.failure(
                        ContractSignStatus.CONTRACT_ALREADY_SIGNED
                );
            } catch (RuntimeException exception) {
                return SignLoanContractResult.failure(
                        ContractSignStatus.CONTRACT_SIGN_FAILED
                );
            }
        }
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
