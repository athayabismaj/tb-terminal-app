package com.tbterminal.app.data.repository

import com.tbterminal.app.data.model.CheckoutPreview
import com.tbterminal.app.data.model.CheckoutPreviewCommand
import com.tbterminal.app.data.model.CheckoutReceipt
import com.tbterminal.app.data.model.CheckoutSubmitCommand

/** Implementasi online: [com.tbterminal.app.data.repository.v1.V1CheckoutRepository] (`/api/v1/sales/checkout`). */
interface CheckoutRepository {
    suspend fun previewCheckout(command: CheckoutPreviewCommand): RepositoryResult<CheckoutPreview>
    suspend fun submitCheckout(command: CheckoutSubmitCommand): RepositoryResult<CheckoutReceipt>
}
