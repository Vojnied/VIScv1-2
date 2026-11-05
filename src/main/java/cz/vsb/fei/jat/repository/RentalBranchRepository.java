package cz.vsb.fei.jat.repository;

import cz.vsb.fei.jat.domain.RentalBranch;

import java.util.List;
import java.util.Optional;

public interface RentalBranchRepository {

    Optional<RentalBranch> findById(int id);

    List<RentalBranch> findAll();

    RentalBranch insert(RentalBranch branch);
}
