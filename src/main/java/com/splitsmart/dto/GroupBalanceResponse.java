package com.splitsmart.dto;

import java.util.List;

public record GroupBalanceResponse(
        Long groupId,
        String groupName,
        List<MemberBalance> balances,
        List<SuggestedTransfer> suggestedSettlements
) {
}
