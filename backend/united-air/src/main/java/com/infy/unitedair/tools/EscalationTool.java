package com.infy.unitedair.tools;

import com.infy.unitedair.config.UserContext;
import com.infy.unitedair.dto.EscalationRequest;
import com.infy.unitedair.dto.EscalationResponse;
import com.infy.unitedair.service.AuditContext;
import com.infy.unitedair.service.AuditService;
import com.infy.unitedair.service.EscalationService;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.stereotype.Component;

@Component
public class EscalationTool {

	private final ToolCallTracker toolCallTracker;
	private final EscalationService escalationService;
	private final AuditService auditService;
	private final AuditContext auditContext;
	private final UserContext userContext;

	public EscalationTool(ToolCallTracker toolCallTracker,
						  EscalationService escalationService,
						  AuditService auditService,
						  AuditContext auditContext,
						  UserContext userContext) {
		this.toolCallTracker = toolCallTracker;
		this.escalationService = escalationService;
		this.auditService = auditService;
		this.auditContext = auditContext;
		this.userContext = userContext;
	}

	@Tool(name = "EscalationTool", description = "Escalates unresolved booking disputes, refund denials, and fraud allegations to Customer Support Manager or DGCA Grievance Officer.")
	public String escalate(String summary,
					   String issueType,
					   String pnr,
					   String target) {
		toolCallTracker.record("EscalationTool");

		EscalationRequest request = new EscalationRequest();
		request.setUserId(userContext.userId());
		request.setPnr(pnr);
		request.setIssueType(issueType);
		request.setSummary(summary);
		request.setSessionId(auditContext.sessionId());
		request.setTarget(target);

		String raisedByUserId = userContext.userId();
		EscalationResponse response = escalationService.createEscalation(request, raisedByUserId);
                        
		String output;
		if (response.getEscalationId() == null) {
			output = "Escalation rejected: " + response.getMessage();
		} else {
			output = "Escalation created: id=" + response.getEscalationId()
					+ " | target=" + response.getTarget()
					+ " | status=" + response.getStatus();
		}

		auditService.record(auditContext.sessionId(), "EscalationTool",
				"{\"userId\":\"" + userContext.userId() + "\",\"pnr\":\"" + pnr + "\",\"issueType\":\"" + issueType + "\"}",
				output, auditContext.actorRole(), pnr);
		return output;
	}

}
