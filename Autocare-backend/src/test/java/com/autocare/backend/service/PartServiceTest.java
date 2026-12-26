package com.autocare.backend.service;

import com.autocare.backend.entity.Part;
import com.autocare.backend.repository.PartRepository;
import com.autocare.backend.repository.InventoryTransactionRepository;
import com.autocare.backend.repository.ServiceRecordRepository;
import com.autocare.backend.repository.ServiceRecordItemRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PartServiceTest {

    @Mock private PartRepository partRepository;
    @Mock private InventoryTransactionRepository transactionRepository;
    @Mock private ServiceRecordRepository serviceRecordRepository;
    @Mock private ServiceRecordItemRepository serviceRecordItemRepository;

    @InjectMocks private PartService partService;

    private Part part;

    @BeforeEach
    void setUp() {
        part = new Part();
        part.setPartId(1L);
        part.setPartName("Brake Pad");
        part.setDescription("Front brake pad");
        part.setCategory("Brakes");
        part.setQuantityInStock(10);
        part.setReorderLevel(3);
        part.setPurchasePrice(new BigDecimal("500.00"));
        part.setSellingPrice(new BigDecimal("750.00"));
        part.setSupplierName("Auto Parts Supplier");
        part.setActive(true);
    }

    @Test
    void addPartShouldSavePartAndOpeningStockTransaction() {
        when(partRepository.existsByPartNameIgnoreCase("Brake Pad")).thenReturn(false);
        when(partRepository.save(any(Part.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Part saved = partService.addPart(part);

        assertEquals("Brake Pad", saved.getPartName());
        assertTrue(saved.isActive());
        verify(partRepository).save(part);
        ArgumentCaptor<com.autocare.backend.entity.InventoryTransaction> captor =
                ArgumentCaptor.forClass(com.autocare.backend.entity.InventoryTransaction.class);
        verify(transactionRepository).save(captor.capture());
        assertEquals("STOCK_IN", captor.getValue().getTransactionType());
        assertEquals(10, captor.getValue().getQuantity());
    }

    @Test
    void addPartShouldRejectDuplicateName() {
        when(partRepository.existsByPartNameIgnoreCase("Brake Pad")).thenReturn(true);

        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> partService.addPart(part));

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());
        verify(partRepository, never()).save(any());
    }

    @Test
    void addPartShouldRejectNegativeOpeningStock() {
        part.setQuantityInStock(-1);

        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> partService.addPart(part));

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        verify(partRepository, never()).save(any());
    }

    @Test
    void addStockShouldIncreaseQuantityAndRecordTransaction() {
        when(partRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(part));
        when(partRepository.save(any(Part.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Part updated = partService.addStock(1L, 5);

        assertEquals(15, updated.getQuantityInStock());
        verify(transactionRepository).save(any(com.autocare.backend.entity.InventoryTransaction.class));
    }

    @Test
    void reduceStockShouldDecreaseQuantityAndRecordTransaction() {
        when(partRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(part));
        when(partRepository.save(any(Part.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Part updated = partService.reduceStock(1L, 4);

        assertEquals(6, updated.getQuantityInStock());
        ArgumentCaptor<com.autocare.backend.entity.InventoryTransaction> captor =
                ArgumentCaptor.forClass(com.autocare.backend.entity.InventoryTransaction.class);
        verify(transactionRepository).save(captor.capture());
        assertEquals("STOCK_OUT", captor.getValue().getTransactionType());
    }

    @Test
    void reduceStockShouldRejectQuantityGreaterThanAvailableStock() {
        when(partRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(part));

        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> partService.reduceStock(1L, 11));

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());
        assertEquals(10, part.getQuantityInStock());
        verify(partRepository, never()).save(any());
        verify(transactionRepository, never()).save(any());
    }

    @Test
    void addStockShouldRejectZeroOrNegativeQuantity() {
        when(partRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(part));

        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> partService.addStock(1L, 0));

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        verify(partRepository, never()).save(any());
    }

    @Test
    void getLowStockPartsShouldReturnPartsAtOrBelowReorderLevel() {
        Part lowStock = new Part();
        lowStock.setQuantityInStock(2);
        lowStock.setReorderLevel(5);
        Part sufficientStock = new Part();
        sufficientStock.setQuantityInStock(8);
        sufficientStock.setReorderLevel(5);
        when(partRepository.findAll()).thenReturn(List.of(lowStock, sufficientStock));

        List<Part> result = partService.getLowStockParts();

        assertEquals(1, result.size());
        assertSame(lowStock, result.get(0));
    }
}
