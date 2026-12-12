package com.food.mall.traceability.infrastructure.out.dynamodb.extension;

import com.food.mall.traceability.infrastructure.out.dynamodb.customextension.HistoryAppendExtension;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbExtensionContext;
import software.amazon.awssdk.enhanced.dynamodb.extensions.WriteModification;
import software.amazon.awssdk.enhanced.dynamodb.internal.operations.OperationName;
import software.amazon.awssdk.enhanced.dynamodb.update.SetAction;
import software.amazon.awssdk.enhanced.dynamodb.update.UpdateExpression;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class HistoryAppendExtensionTest {

    private static final String HISTORY = "history";
    private static final AttributeValue NEW_CHANGES = AttributeValue.fromL(List.of(AttributeValue.fromM(Map.of(
            "status", AttributeValue.fromS("PENDING"),
            "dateTime", AttributeValue.fromS("2026-12-11T15:00:15.123456000-05:00[America/Bogota]")))));
    private static final Map<String, AttributeValue> ITEM_WITH_HISTORY = Map.of(
            "orderId", AttributeValue.fromN("1"),
            "restaurantId", AttributeValue.fromN("3"),
            HISTORY, NEW_CHANGES);
    private static final Map<String, AttributeValue> ITEM_WITHOUT_HISTORY = Map.of(
            "orderId", AttributeValue.fromN("1"),
            "restaurantId", AttributeValue.fromN("3"));

    private final HistoryAppendExtension historyAppendExtension = new HistoryAppendExtension();

    @Mock
    private DynamoDbExtensionContext.BeforeWrite context;

    // Runs the extension for an updateItem carrying the given item
    private WriteModification updateWith(Map<String, AttributeValue> item) {
        when(context.operationName()).thenReturn(OperationName.UPDATE_ITEM);
        when(context.items()).thenReturn(item);
        return historyAppendExtension.beforeWrite(context);
    }

    // The only action of the update expression, as a SetAction
    private SetAction appendAction(WriteModification modification) {
        UpdateExpression updateExpression = modification.updateExpression();
        assertEquals(1, updateExpression.setActions().size());
        assertTrue(updateExpression.removeActions().isEmpty());
        assertTrue(updateExpression.addActions().isEmpty());
        assertTrue(updateExpression.deleteActions().isEmpty());
        return assertInstanceOf(SetAction.class, updateExpression.setActions().getFirst());
    }

    @ParameterizedTest
    @EnumSource(value = OperationName.class, names = "UPDATE_ITEM", mode = EnumSource.Mode.EXCLUDE)
    void beforeWriteShouldNotChangeAnythingWhenTheOperationIsNotAnUpdate(OperationName operationName) {
        when(context.operationName()).thenReturn(operationName);

        WriteModification modification = historyAppendExtension.beforeWrite(context);

        assertNull(modification.transformedItem());
        assertNull(modification.updateExpression());
        assertNull(modification.additionalConditionalExpression());
    }

    @Test
    void beforeWriteShouldNotChangeAnythingWhenTheUpdateHasNoHistory() {
        WriteModification modification = updateWith(ITEM_WITHOUT_HISTORY);

        assertNull(modification.transformedItem());
        assertNull(modification.updateExpression());
    }

    @Test
    void beforeWriteShouldRemoveTheHistoryFromTheItemAndKeepTheOtherAttributes() {
        WriteModification modification = updateWith(ITEM_WITH_HISTORY);

        // without history in the item, the regular SET does not replace the list
        assertFalse(modification.transformedItem().containsKey(HISTORY));
        assertEquals(ITEM_WITHOUT_HISTORY, modification.transformedItem());
    }

    @Test
    void beforeWriteShouldNotModifyTheItemOfTheContext() {
        updateWith(ITEM_WITH_HISTORY);

        assertTrue(ITEM_WITH_HISTORY.containsKey(HISTORY));
    }

    @Test
    void beforeWriteShouldAppendTheNewChangesToTheStoredHistory() {
        SetAction action = appendAction(updateWith(ITEM_WITH_HISTORY));

        assertEquals("#history", action.path());
        assertEquals("list_append(if_not_exists(#history, :emptyHistory), :newChanges)", action.value());
        assertEquals(Map.of("#history", HISTORY), action.expressionNames());
    }

    @Test
    void beforeWriteShouldSendTheNewChangesAndAnEmptyListForTheFirstStatus() {
        SetAction action = appendAction(updateWith(ITEM_WITH_HISTORY));

        assertEquals(Map.of(
                ":emptyHistory", AttributeValue.fromL(List.of()),
                ":newChanges", NEW_CHANGES), action.expressionValues());
    }
}
