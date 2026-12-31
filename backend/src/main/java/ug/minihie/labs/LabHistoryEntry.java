package ug.minihie.labs;

import java.util.List;

// One lab order with every result recorded against it, oldest first. A
// result can be preliminary and later finalized or corrected, so an order
// may carry several (see ObservationStatus).
public record LabHistoryEntry(ServiceRequestResponse order, List<ObservationResponse> results) {
}
