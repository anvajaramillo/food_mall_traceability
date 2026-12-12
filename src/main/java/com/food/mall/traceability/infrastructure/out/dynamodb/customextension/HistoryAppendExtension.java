package com.food.mall.traceability.infrastructure.out.dynamodb.customextension;

import software.amazon.awssdk.enhanced.dynamodb.DynamoDbEnhancedClientExtension;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbExtensionContext;
import software.amazon.awssdk.enhanced.dynamodb.extensions.WriteModification;
import software.amazon.awssdk.enhanced.dynamodb.internal.operations.OperationName;
import software.amazon.awssdk.enhanced.dynamodb.update.SetAction;
import software.amazon.awssdk.enhanced.dynamodb.update.UpdateExpression;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

// the enhanced client replaces a list on updateItem; this extension turns the history into an append,
// so DynamoDB adds the new entries in the same atomic call (no read before writing)
public final class HistoryAppendExtension implements DynamoDbEnhancedClientExtension {

    private static final String HISTORY = "history";
    private static final String HISTORY_NAME = "#history";
    private static final String EMPTY_HISTORY_VALUE = ":emptyHistory";
    private static final String NEW_CHANGES_VALUE = ":newChanges";

    @Override
    public WriteModification beforeWrite(DynamoDbExtensionContext.BeforeWrite context) {
        // if is different from update or item does not have "history" then do nothing
        if (context.operationName() != OperationName.UPDATE_ITEM || !context.items().containsKey(HISTORY)) {
            return WriteModification.builder().build();
        }

        Map<String, AttributeValue> item = new HashMap<>(context.items());
        // history is removed from the regular SET (which would replace the list)...
        //the data is not removed, is only removed from the initial SET query
        AttributeValue newChanges = item.remove(HISTORY);

        // ...and appended instead; if_not_exists covers the first status of the order
        SetAction appendHistory = SetAction.builder()
                .path(HISTORY_NAME)
                .value("list_append(if_not_exists(" + HISTORY_NAME + ", " + EMPTY_HISTORY_VALUE + "), "
                        + NEW_CHANGES_VALUE + ")")
                .putExpressionName(HISTORY_NAME, HISTORY)
                .putExpressionValue(EMPTY_HISTORY_VALUE, AttributeValue.fromL(List.of()))
                .putExpressionValue(NEW_CHANGES_VALUE, newChanges)
                .build();

        //add again history to the SET query but with list_append(if_not_exists ....
        return WriteModification.builder()
                .transformedItem(item)
                .updateExpression(UpdateExpression.builder().addAction(appendHistory).build())
                .build();
    }
}
