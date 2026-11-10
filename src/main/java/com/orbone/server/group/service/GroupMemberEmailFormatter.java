package com.orbone.server.group.service;

final class GroupMemberEmailFormatter {

  private GroupMemberEmailFormatter() {}

  static String format(String email, boolean canViewFullEmail) {
    if (email == null) {
      return null;
    }
    if (canViewFullEmail) {
      return email;
    }

    int atIndex = email.indexOf('@');
    if (atIndex <= 0) {
      return "***";
    }

    String localPart = email.substring(0, atIndex);
    int visibleLength = Math.min(2, localPart.length());
    return localPart.substring(0, visibleLength) + "***" + email.substring(atIndex);
  }
}
