package com.scc.model;

public record Claim(
        int id,
        int itemId,
        int claimantId,
        String claimantName,
        String contactNumber,
        String address,
        String proofDetails,
        String claimStatus,
        String claimedAt
) {
    @Override
    public String toString() {
        return "[" + id + "] Item ID: " + itemId
                + " - Claimant: " + claimantName + " (User ID: " + claimantId
                + ", " + contactNumber + ", " + address + ")"
                + " [Proof: " + proofDetails + "] Status: " + claimStatus
                + " at " + claimedAt;
    }
}