package com.project.loan.c04.borrower;

/* UC-10 的两个公开操作。*/
public interface BorrowerInfoUseCase {

    BorrowerSearchResult searchBorrowers(BorrowerSearchCommand command);

    BorrowerDetailResult queryBorrower(BorrowerDetailCommand command);
}
