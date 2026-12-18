/* Part of the Programming the Internet of Things project; see repository LICENSE. */
package programmingtheiot.data;

import java.io.Serializable;
import programmingtheiot.common.ConfigConst;

/** Carries actuator command, value, and response status using the CDA JSON fields. */
public class ActuatorData extends BaseIotData implements Serializable
{
    private static final long serialVersionUID = 1L;
    private int command;
    private float value;
    private boolean isResponse;

    /** Initialize a request with base metadata and zero command/value. */
    public ActuatorData()
    {
        super();
    }

    /** Return the command code. */
    public int getCommand()
    {
        return this.command;
    }

    /** Return the requested or reported actuator value. */
    public float getValue()
    {
        return this.value;
    }

    /** Return whether this message represents an actuator response. */
    public boolean isResponseFlagEnabled()
    {
        return this.isResponse;
    }

    /** Mark this message as a response. */
    public void setAsResponse()
    {
        this.isResponse = true;
    }

    /** Set the actuator command code. */
    public void setCommand(int command)
    {
        this.command = command;
    }

    /** Set the numeric actuator value. */
    public void setValue(float val)
    {
        this.value = val;
    }

    /** Return common metadata followed by command, response status, and value. */
    @Override
    public String toString()
    {
        return super.toString() + "," + ConfigConst.COMMAND_PROP + "=" + this.command
            + "," + ConfigConst.IS_RESPONSE_PROP + "=" + this.isResponse
            + "," + ConfigConst.VALUE_PROP + "=" + this.value;
    }

    /** Copy all actuator-specific fields from another actuator message. */
    @Override
    protected void handleUpdateData(BaseIotData data)
    {
        if (data instanceof ActuatorData) {
            ActuatorData other = (ActuatorData) data;
            this.command = other.getCommand();
            this.value = other.getValue();
            this.isResponse = other.isResponseFlagEnabled();
        }
    }
}
