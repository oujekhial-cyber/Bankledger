package com.rahim.paperlauncher

import org.junit.Test

class UpdatePolicyTest {
    private val current=AppIdentity("com.rahim.paperlauncher",1001,setOf("same-certificate"))
    @Test fun newerSameCertificateIsAccepted(){requireCompatibleUpdate(current,current.copy(version=1002))}
    @Test(expected=IllegalArgumentException::class) fun olderVersionRejected(){requireCompatibleUpdate(current,current.copy(version=1000))}
    @Test(expected=IllegalArgumentException::class) fun equalVersionRejected(){requireCompatibleUpdate(current,current)}
    @Test(expected=IllegalArgumentException::class) fun otherPackageRejected(){requireCompatibleUpdate(current,current.copy(packageName="other",version=1002))}
    @Test(expected=IllegalArgumentException::class) fun differentSignerRejected(){requireCompatibleUpdate(current,current.copy(certificates=setOf("other"),version=1002))}
    @Test(expected=IllegalArgumentException::class) fun missingSignersRejected(){requireCompatibleUpdate(current.copy(certificates=emptySet()),current.copy(version=1002))}
}
