#ifndef MSGSERVICE_H
#define MSGSERVICE_H

#include <Arduino.h>
#include "Msg.h"

class MsgService {
public:
    static void init();
    static bool isMsgAvailable();
    static Msg* receiveMsg();
    static void sendMsg(const Msg& msg); 
    
private:
    static Msg* currentMsg;
    static bool msgAvailable;
};

#endif
