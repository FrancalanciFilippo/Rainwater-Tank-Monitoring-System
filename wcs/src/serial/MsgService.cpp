#include "MsgService.h"

Msg* MsgService::currentMsg = nullptr;
bool MsgService::msgAvailable = false;

void MsgService::init() {
    Serial.begin(9600);
    currentMsg = nullptr;
    msgAvailable = false;
}

bool MsgService::isMsgAvailable() {
    if (msgAvailable) {
        return true;
    }

    if (Serial.available() > 0) {
        String buffer = Serial.readStringUntil('\n');
        buffer.trim();
        
        int separatorIndex = buffer.indexOf(':');
        if (separatorIndex != -1) {
            String typeStr = buffer.substring(0, separatorIndex);
            int typeIndex = typeStr.toInt();
            String content = buffer.substring(separatorIndex + 1);
            currentMsg = new Msg((MessageType)typeIndex, content);
            msgAvailable = true;
        }
    }
    return msgAvailable;
}

Msg* MsgService::receiveMsg() {
    if (!msgAvailable) return nullptr;
    msgAvailable = false;
    Msg* temp = currentMsg;
    currentMsg = nullptr; 
    return temp;
}

void MsgService::sendMsg(const Msg& msg) {
    Serial.println(String(msg.getType()) + ":" + msg.getContent());
}
