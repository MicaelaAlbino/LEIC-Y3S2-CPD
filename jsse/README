SecTimeClient.java and SecTimeServer.java are a secure version ot TimeClient.java 
and TimeServer.java already provided as examples for the students. They use 
SSLSockets instead of Sockets and they are as simple as I was able to come up with.

Note that the server is not very robust. For example, if I run TimeClient, 
SecTimeServer will raise an exception with message "Unsupported or unrecognized 
SSL message" and exit.

Actually, they might have been made simpler by not selecting the protocol nor 
the cipher suite. This would have saved us two calls in each program, but it is 
not recommended because the level of security would then be determined by the 
defaults of the JSSE provider.

The client is not authenticated, but the server is. This is the usual setting on
the web, i.e. when using HTTPS. It is also appropriate for the CPD project, because 
users will be authenticated using a password. To authenticate the client using 
certificates (public keys) you can uncomment line 33 in SecTimeServer.java

Neither SecTimerServer.java nor SecTimerClient.java handle keys/certificates
explicitly, i.e. via an API. This makes the code simpler at the cost of requiring
the definition of appropriate properties in the command line. (Please note that 
Java properties are case sensitive and this is often a source of problems.)

Because defining the properties in the command line is tedious and error prone, 
we use the scripts run_server.sh and run_client.sh. As you can see, run_server.sh 
uses a keystore, server.keys, because it needs its private key to authenticate 
itself with the client. On the other hand, run_client.sh uses a truststore, file 
named truststore, because it needs to use the server public key to authenticate it.

I have also created a keystore for authentication of the client, client.keys, and 
I added its certificate to the truststore, i.e. the file truststore includes
the certificates of both the server and the client, to avoid having to use
yet another file. In the real world, we can expect the client and the server to
use different truststores, as they may trust different entities. 

Thus to authenticate also the client, you need not only to uncomment line 33 in 
SecTimeServer.java but to define the properties for the client keystore and its
password on the client, as it will need its private key, and the truststore and 
its password on the server, as it will need the client's public key, which is
in the truststore, to authenticate the client. The scripts run_server.sh and
run_client.sh already include the respective commands but they are commented.

To generate the keystores and the truststore I used the script genkeystore.sh. 
If you want to run this script yourself, you will have to type "yes", when asked
if you trust the certificate. Otherwise the certificate will not be added to
the truststore.

If you wish to list the contents of a keystore or trustore you can use the 
following command:

$ keytool -list -keystore <file_name>

When asked for the password you must type "123456", which is the password I
used to "protect" both the keystores and the truststore.

If you want detailed information, add the -v option to the command above.

I tried to use the command -printcert to display that information:

$ keytool -printcert -keystore <file_name>

but the command just hanged.

I was able to use -printcert only with certificate files. E.g.:

$ keytool -printcert -file client.cert

Note that these files are not protected by password.

IMPORTANT- Java has a keystore with the certificates of trusted Certificate
Authorities, whose content you can list using the command:

$ keytool -list -cacerts

when asked for a password, just type the enter key. In my system (using
OpenJDK), this reports 147 certificates. Most likely, some CAs have more than
one certificate, but these are just too many (like in our browsers). We are 
supposed to trust on all of these, even if you have never heard about most
of them :(

