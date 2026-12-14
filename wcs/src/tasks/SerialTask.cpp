#include "SerialTask.h"

SerialTask::SerialTask() {}

void SerialTask::init(int period)
{
    Task::init(period);
    MsgService::init();
    currentState = UNCONNECTED;
}

void SerialTask::tick()
{
    if (MsgService::isMsgAvailable())
    {
        Msg *msg = MsgService::receiveMsg();

        if (msg != nullptr)
        {
            String content = msg->getContent();
            MessageType msgType = msg->getType();
            
            if (msgType == SWITCH_STATE)
            {
                if (content == String(UNCONNECTED))
                {
                    currentState = UNCONNECTED;
                }
                else if (content == String(AUTOMATIC))
                {
                    currentState = AUTOMATIC;
                }
                else if (content == String(MANUAL))
                {
                    currentState = MANUAL;
                }
            }
            else if (msgType == AUTOMATIC_COMMAND)
            {
                if (currentState == AUTOMATIC)
                {
                    if (content == String(CLOSE))
                        valvePercentOpen = 0;
                    else if (content == String(OPEN))
                        valvePercentOpen = 100;
                    else if (content == String(HALF_OPEN))
                        valvePercentOpen = 50;
                }
            }

            else if(msgType == PERCENT && currentState == MANUAL)
            {
                int val = content.toInt();
                valvePercentOpen = val;
            }
            delete msg;
        }
    }
}
