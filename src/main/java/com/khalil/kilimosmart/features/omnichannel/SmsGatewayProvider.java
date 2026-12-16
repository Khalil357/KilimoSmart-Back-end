package com.khalil.kilimosmart.features.omnichannel;

/**
 * Dependency Inversion & Open/Closed: allows plugging in Africa's Talking, Twilio, or local SMPP gateways
 * without changing OmnichannelMessagingService.
 */
public interface SmsGatewayProvider {
    String getChannelName();
    String dispatchSms(String normalizedPhoneE164, String message);
}
