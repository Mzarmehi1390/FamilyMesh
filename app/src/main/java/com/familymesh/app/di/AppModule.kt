package com.familymesh.app.di

import com.familymesh.app.mesh.MeshRuntime
import com.familymesh.core.common.domain.DeviceMembershipRepository
import com.familymesh.core.common.domain.DeviceRemovalService
import com.familymesh.core.common.domain.OwnerDecisionLedgerRepository
import com.familymesh.core.common.domain.FamilyLeaveService
import com.familymesh.core.common.domain.FamilySpaceRepository
import com.familymesh.core.common.domain.EnrollmentNonceStore
import com.familymesh.core.common.domain.EnrollmentDecisionRepository
import com.familymesh.core.common.domain.EnrollmentFinalizationRepository
import com.familymesh.core.common.domain.InitialOwnerTrustRepository
import com.familymesh.core.common.domain.InitialOwnerPinRepository
import com.familymesh.core.common.domain.FamilyAuthorizationService
import com.familymesh.core.common.domain.TrustedFamilyMembershipResolver
import com.familymesh.core.common.domain.AppLockRepository
import com.familymesh.core.common.domain.AppearanceSettings
import com.familymesh.core.common.domain.invitation.InvitationRepository
import com.familymesh.core.common.domain.invitation.ReceivedInvitationRepository
import com.familymesh.core.common.domain.messaging.MessagingRepository
import com.familymesh.core.common.domain.messaging.MessageDeletionStore
import com.familymesh.app.mesh.RelayEndpointSource
import com.familymesh.core.common.domain.messaging.ConversationChainRepository
import com.familymesh.core.common.domain.messaging.PeerAgreementKeyRepository
import com.familymesh.core.storage.FamilyMeshPreferences
import com.familymesh.core.storage.DataStoreAppearanceSettings
import com.familymesh.core.storage.DataStoreRelaySettings
import com.familymesh.core.storage.RelaySettings
import com.familymesh.core.storage.LocalProfileRepository
import com.familymesh.core.storage.PreferencesAppLockRepository
import com.familymesh.core.storage.family.FamilyMeshDatabase
import com.familymesh.core.storage.family.LocalAuthenticatedMembershipResolver
import com.familymesh.core.storage.family.RoomConversationChainRepository
import com.familymesh.core.storage.family.RoomDeviceMembershipRepository
import com.familymesh.core.storage.family.RoomFamilySpaceRepository
import com.familymesh.core.storage.family.RoomEnrollmentNonceStore
import com.familymesh.core.storage.family.RoomEnrollmentDecisionRepository
import com.familymesh.core.storage.family.RoomEnrollmentFinalizationRepository
import com.familymesh.core.storage.family.RoomInitialOwnerTrustRepository
import com.familymesh.core.storage.family.RoomInitialOwnerPinRepository
import com.familymesh.core.storage.family.RoomInvitationRepository
import com.familymesh.core.storage.family.RoomMessagingRepository
import com.familymesh.core.storage.family.RoomPeerAgreementKeyRepository
import com.familymesh.core.storage.family.RoomReceivedInvitationRepository
import com.familymesh.core.crypto.AndroidKeystoreAgreementKeyManager
import com.familymesh.core.crypto.AgreementKeyBindingIssuer
import com.familymesh.core.crypto.FamilyInvitationSigner
import com.familymesh.core.crypto.DeviceAgreementKeyManager
import com.familymesh.core.crypto.MessageCipherSuite
import com.familymesh.core.storage.family.RoomOwnerDecisionLedgerRepository
import com.familymesh.core.identity.OwnerDecisionIssuanceService
import com.familymesh.core.identity.OwnerInboxService
import com.familymesh.core.identity.EnrollmentDecisionSigner
import com.familymesh.core.identity.DeviceEnrollmentProofAcceptanceService
import com.familymesh.core.identity.EnrollmentDecisionAcceptanceService
import com.familymesh.core.identity.EnrollmentFinalizationService
import com.familymesh.core.identity.AndroidKeystoreDeviceKeyManager
import com.familymesh.core.identity.DeviceKeyManager
import com.familymesh.core.identity.DeviceKeySecurityInfoProvider
import com.familymesh.core.identity.DeviceMessageSigner
import com.familymesh.core.identity.InitialOwnerTrustBundleService
import com.familymesh.core.messaging.AgreementKeyAcceptanceService
import com.familymesh.core.messaging.AgreementKeyRotationService
import com.familymesh.core.messaging.InvitationAcceptanceService
import com.familymesh.core.crypto.DeviceRemovalNoticeSigner
import com.familymesh.core.messaging.RemovalNoticeAcceptanceService
import com.familymesh.core.messaging.RemovalPropagationService
import com.familymesh.core.crypto.InvitationClaimSigner
import com.familymesh.core.messaging.InvitationClaimAcceptanceService
import com.familymesh.core.messaging.InvitationClaimIssuanceService
import com.familymesh.core.messaging.ConversationRatchetService
import com.familymesh.core.messaging.FamilyPairingService
import com.familymesh.core.messaging.InvitationOnboardingService
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module

val appModule = module {
    single { AndroidKeystoreDeviceKeyManager(androidContext()) }
    single<DeviceKeyManager> { get<AndroidKeystoreDeviceKeyManager>() }
    single<DeviceKeySecurityInfoProvider> { get<AndroidKeystoreDeviceKeyManager>() }
    single<DeviceMessageSigner> { get<AndroidKeystoreDeviceKeyManager>() }
    single { FamilyMeshPreferences(androidContext()) }
    single<RelaySettings> { DataStoreRelaySettings(get<FamilyMeshPreferences>().dataStore) }
    single { LocalProfileRepository(get<FamilyMeshPreferences>().dataStore) }
    single<AppLockRepository> { PreferencesAppLockRepository(get<FamilyMeshPreferences>().dataStore) }
    single<AppearanceSettings> { DataStoreAppearanceSettings(get<FamilyMeshPreferences>().dataStore) }
    single { FamilyMeshDatabase.create(androidContext()) }
    single<EnrollmentNonceStore> { RoomEnrollmentNonceStore(get<FamilyMeshDatabase>().enrollmentNonceDao()) }
    single<EnrollmentDecisionRepository> { RoomEnrollmentDecisionRepository(get<FamilyMeshDatabase>().enrollmentNonceDao()) }
    single<EnrollmentFinalizationRepository> { RoomEnrollmentFinalizationRepository(get<FamilyMeshDatabase>().enrollmentNonceDao()) }
    single<InitialOwnerTrustRepository> { RoomInitialOwnerTrustRepository(get<FamilyMeshDatabase>().familySpaceDao()) }
    single<InitialOwnerPinRepository> { RoomInitialOwnerPinRepository(get<FamilyMeshDatabase>().familySpaceDao()) }
    single { DeviceEnrollmentProofAcceptanceService(get()) }
    single { EnrollmentDecisionAcceptanceService(get(), get()) }
    single { EnrollmentFinalizationService(get(), get(), get(), get()) }
    single { InitialOwnerTrustBundleService(get(), get(), get()) }
    single<FamilySpaceRepository> {
        RoomFamilySpaceRepository(get<FamilyMeshDatabase>().familySpaceDao())
    }
    single { AndroidKeystoreAgreementKeyManager(androidContext()) }
    single<DeviceAgreementKeyManager> { get<AndroidKeystoreAgreementKeyManager>() }
    single { AgreementKeyBindingIssuer(get<DeviceMessageSigner>()) }
    single { MessageCipherSuite(get<DeviceAgreementKeyManager>()) }
    single<MessagingRepository> {
        RoomMessagingRepository(get<FamilyMeshDatabase>().messagingDao())
    }
    single<MessageDeletionStore> {
        RoomMessagingRepository(get<FamilyMeshDatabase>().messagingDao())
    }
    single<PeerAgreementKeyRepository> {
        RoomPeerAgreementKeyRepository(get<FamilyMeshDatabase>().messagingDao())
    }
    single { AgreementKeyAcceptanceService(get<PeerAgreementKeyRepository>(), get<ConversationChainRepository>()) }
    single { AgreementKeyRotationService(get<DeviceKeyManager>(), get<DeviceAgreementKeyManager>(), AgreementKeyBindingIssuer(get<DeviceMessageSigner>()), get<ConversationChainRepository>()) }
    single<TrustedFamilyMembershipResolver> {
        LocalAuthenticatedMembershipResolver(
            familySpaceDao = get<FamilyMeshDatabase>().familySpaceDao(),
            enrollmentNonceDao = get<FamilyMeshDatabase>().enrollmentNonceDao(),
        )
    }
    single { FamilyAuthorizationService(get<TrustedFamilyMembershipResolver>()) }
    single<InvitationRepository> {
        RoomInvitationRepository(get<FamilyMeshDatabase>().invitationDao())
    }
    single { FamilyInvitationSigner(get<DeviceMessageSigner>()) }
    single { InvitationAcceptanceService() }
    single<ReceivedInvitationRepository> {
        RoomReceivedInvitationRepository(get<FamilyMeshDatabase>().receivedInvitationDao())
    }
    single { InvitationOnboardingService(get(), get()) }
    single {
        FamilyPairingService(
            messageSigner = get<DeviceMessageSigner>(),
            claimIssuance = get(),
            proofAcceptance = get<DeviceEnrollmentProofAcceptanceService>(),
            claimAcceptance = get(),
            familySpaces = get(),
        )
    }
    single<ConversationChainRepository> {
        RoomConversationChainRepository(get<FamilyMeshDatabase>().conversationChainDao())
    }
    single { ConversationRatchetService(get(), get()) }
    single { InvitationClaimAcceptanceService(get(), get()) }
    single { InvitationClaimSigner(get<DeviceMessageSigner>()) }
    single { InvitationClaimIssuanceService(get(), get()) }
    single<DeviceMembershipRepository> {
        RoomDeviceMembershipRepository(
            familySpaceDao = get<FamilyMeshDatabase>().familySpaceDao(),
            enrollmentNonceDao = get<FamilyMeshDatabase>().enrollmentNonceDao(),
        )
    }
    single { DeviceRemovalService(get(), get(), get(), get(), get()) }
    single<OwnerDecisionLedgerRepository> {
        RoomOwnerDecisionLedgerRepository(get<FamilyMeshDatabase>().ownerDecisionDao())
    }
    single { OwnerDecisionIssuanceService(EnrollmentDecisionSigner(get(), get(), get()), get()) }
    single { OwnerInboxService(get()) }
    single { FamilyLeaveService(get(), get(), get()) }
    single { DeviceRemovalNoticeSigner(get<DeviceMessageSigner>()) }
    single { RemovalNoticeAcceptanceService(get(), get(), get()) }
    single { RemovalPropagationService(get(), get(), get(), get(), get(), get()) }
    single {
        MeshRuntime(
            context = androidContext(),
            deviceKeyManager = get(),
            cipherSuite = get(),
            repository = get(),
            agreementKeys = get(),
            agreementKeyAcceptanceService = get(),
            ratchet = get(),
            rotationService = get(),
            finalization = get(),
            familySpaces = get(),
            noticeAcceptance = get(),
            relayEndpointSource = RelayEndpointSource { get<RelaySettings>().endpoint() },
        )
    }
}
